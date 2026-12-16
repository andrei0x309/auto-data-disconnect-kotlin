//@ts-nocheck
import { $ } from "bun";
import { mkdir, readdir, rename, rm } from "node:fs/promises";
import { join } from "node:path";
import { frameAllScreenshots } from "./frame-screenshots";

const AVD_NAME = "Small_Phone";
const APP_ID = "eu.flashsoft.automatic_data_disconnect";
const YAML_PATH = "scripts/yaml/maestro.yml";
const APK_PATH = "android/app/build/outputs/apk/debug/app-debug.apk";

const PROFILES = [
  {
    name: "Phone (1080x2400)",
    folder: "phoneScreenshots",
    size: "1080x2400",
    density: "420",
  },
  {
    name: "7-inch Tablet",
    folder: "sevenInchScreenshots",
    size: "1200x1920",
    density: "240",
  },
  {
    name: "10-inch Tablet",
    folder: "tenInchScreenshots",
    size: "1600x2560",
    density: "320",
  },
];

const ANDROID_SDK =
  process.env.ANDROID_HOME ||
  process.env.ANDROID_SDK_ROOT ||
  join(process.env.LOCALAPPDATA || "", "Android", "Sdk");

const EMULATOR_DIR = join(ANDROID_SDK, "emulator");
const EMULATOR_BIN = join(
  EMULATOR_DIR,
  process.platform === "win32" ? "emulator.exe" : "emulator"
);

async function isEmulatorRunning(): Promise<boolean> {
  const out = await $`adb devices`.nothrow().text();
  return out
    .split(/\r?\n/)
    .some((line) => line.startsWith("emulator-") && line.includes("\tdevice"));
}

async function waitForBoot(emulatorProc?: Bun.Subprocess) {
  let exitedEarly = false;
  emulatorProc?.exited.then(() => {
    exitedEarly = true;
  });

  console.log("⏳ Waiting for ADB connection...");
  await $`adb wait-for-device`;

  console.log("⏳ Waiting for Android OS to finish booting...");
  while (!exitedEarly) {
    const out = await $`adb shell getprop sys.boot_completed`.nothrow().text();
    if (out.trim() === "1") {
      await Bun.sleep(2000);
      return;
    }
    await Bun.sleep(1500);
  }

  throw new Error("Emulator exited unexpectedly before finishing boot.");
}

async function applyDisplayProfile(size: string, density: string) {
  if (size === "reset") {
    await $`adb shell wm size reset`.quiet();
  } else {
    await $`adb shell wm size ${size}`.quiet();
  }

  if (density === "reset") {
    await $`adb shell wm density reset`.quiet();
  } else {
    await $`adb shell wm density ${density}`.quiet();
  }

  await Bun.sleep(2000);
}

async function flattenLatestPngs(tempDir: string, outDir: string) {
  await rm(outDir, { recursive: true, force: true });
  await mkdir(outDir, { recursive: true });

  const entries = await readdir(tempDir, { recursive: true });
  for (const entry of entries) {
    if (entry.endsWith(".png")) {
      const fileName = entry.split(/[/\\]/).pop()!;
      await rename(join(tempDir, entry), join(outDir, fileName));
    }
  }

  await rm(tempDir, { recursive: true, force: true });
}

async function main() {
  const alreadyRunning = await isEmulatorRunning();
  let emulator: Bun.Subprocess | undefined;

  if (alreadyRunning) {
    console.log("⚡ Emulator is already running! Reusing active session...");
  } else {
    if (!(await Bun.file(EMULATOR_BIN).exists())) {
      throw new Error(`Emulator binary not found at: ${EMULATOR_BIN}`);
    }

    console.log(`🚀 Booting AVD (${AVD_NAME})...`);
    emulator = Bun.spawn([EMULATOR_BIN, "-avd", AVD_NAME, "-no-audio"], {
      cwd: EMULATOR_DIR,
      env: {
        ...process.env,
        ANDROID_HOME: ANDROID_SDK,
        ANDROID_SDK_ROOT: ANDROID_SDK,
      },
      stdout: "ignore",
      stderr: "ignore",
    });
  }

  let initialNightMode = "yes"; // Fallback if reading fails

  try {
    await waitForBoot(emulator);

    // 1. Capture original night mode state ("Night mode: yes" | "no" | "auto")
    const nightOut = await $`adb shell cmd uimode night`.nothrow().text();
    const match = nightOut.match(/Night mode:\s*(yes|no|auto)/i);
    if (match) {
      initialNightMode = match[1].toLowerCase();
    }

    // Enable Dark Mode automatically before first profile
    await $`adb shell cmd uimode night yes`.nothrow().quiet();

    if (await Bun.file(APK_PATH).exists()) {
      console.log("📦 Installing debug APK...");
      await $`adb install -r -d ${APK_PATH}`;
    }

    for (const profile of PROFILES) {
      const outDir = `screenshots/raw/${profile.folder}`;
      const tempDir = `screenshots/.tmp_${profile.folder}`;

      console.log(
        `\n📐 Switching display to ${profile.name} (${profile.size} @ ${profile.density} dpi)...`
      );
      await rm(tempDir, { recursive: true, force: true });
      await applyDisplayProfile(profile.size, profile.density);

      console.log(`📸 Capturing ${profile.folder}...`);
      await $`maestro test --test-output-dir ${tempDir} ${YAML_PATH}`;

      await flattenLatestPngs(tempDir, outDir);
    }
  } finally {
    console.log("\n🧹 Resetting display size, theme & closing app...");
    await $`adb shell wm size reset`.nothrow().quiet();
    await $`adb shell wm density reset`.nothrow().quiet();
    // 2. Restore the original night mode state
    await $`adb shell cmd uimode night ${initialNightMode}`.nothrow().quiet();
    await $`adb shell am force-stop ${APP_ID}`.nothrow().quiet();

    if (!alreadyRunning && emulator) {
      console.log("🛑 Shutting down AVD...");
      await $`adb emu kill`.nothrow().quiet();
      emulator.kill();
    } else {
      console.log("✨ Kept running AVD open.");
    }
  }

  console.log("\n✅ Latest raw screenshots saved to ./screenshots/raw/");
  await frameAllScreenshots();
}

main().catch((err) => {
  console.error("❌ Error:", err.message || err);
  process.exit(1);
});