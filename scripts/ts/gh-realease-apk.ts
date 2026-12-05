//@ts-nocheck
import { $ } from "bun";

// ==========================================
// 1. CONFIGURATION VARIABLES
// ==========================================
const CONFIG = {
  buildGradlePath: "./app/build.gradle.kts", // or "./app/build.gradle"
  debugApkPath: "./app/build/outputs/apk/debug/app-debug.apk",
  changelogPath: "./CHANGELOG.md",
};

// ==========================================
// 2. RELEASE FLOW
// ==========================================
async function main() {
  // Read files
  const gradleText = await Bun.file(CONFIG.buildGradlePath).text();
  const changelogText = await Bun.file(CONFIG.changelogPath).text();

  if (!(await Bun.file(CONFIG.debugApkPath).exists())) {
    throw new Error(`APK not found at: ${CONFIG.debugApkPath}`);
  }

  // Extract versionName
  const versionMatch = gradleText.match(/versionName\s*=?\s*["']([^"']+)["']/);
  if (!versionMatch?.[1]) {
    throw new Error(`Could not find versionName in ${CONFIG.buildGradlePath}`);
  }
  const version = versionMatch[1];
  const tag = version.startsWith("v") ? version : `v${version}`;

  // Extract latest changelog entry
  const logMatch = changelogText.match(/^##\s+(.+?)\r?\n([\s\S]*?)(?=\r?\n##\s+|$)/m);
  if (!logMatch) {
    throw new Error(`Could not parse latest entry in ${CONFIG.changelogPath}`);
  }
  const notes = `## ${logMatch[1].trim()}\n\n${logMatch[2].trim()}`;

  // Create release and upload APK in one command using Bun's shell
  console.log(`🚀 Publishing ${tag} via GitHub CLI...`);
  
  await $`gh release create ${tag} ${CONFIG.debugApkPath} --title "Release ${version}" --notes ${notes} --prerelease`;
  
  console.log("🎉 Done!");
}

main().catch((err) => {
  console.error("❌ Error:", err.message);
  process.exit(1);
});