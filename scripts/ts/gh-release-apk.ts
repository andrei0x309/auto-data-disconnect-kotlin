//@ts-nocheck
import { $ } from "bun";

// ==========================================
// 1. CONFIGURATION VARIABLES
// ==========================================
const CONFIG = {
  buildGradlePath: "./android/app/build.gradle",
  debugApkPath: "./android/app/build/outputs/apk/debug/app-debug.apk",
  changelogPath: "./CHANGELOG.md",
};

// ==========================================
// 2. RELEASE FLOW
// ==========================================
async function main() {
  // Verify APK exists
  if (!(await Bun.file(CONFIG.debugApkPath).exists())) {
    throw new Error(`APK not found at: ${CONFIG.debugApkPath}`);
  }

  // Extract versionName from build.gradle
  const gradleText = await Bun.file(CONFIG.buildGradlePath).text();
  const versionMatch = gradleText.match(/versionName\s*=?\s*["']([^"']+)["']/);
  if (!versionMatch?.[1]) {
    throw new Error(`Could not find versionName in ${CONFIG.buildGradlePath}`);
  }
  const version = versionMatch[1];
  const tag = version.startsWith("v") ? version : `v${version}`;

  // Extract latest changelog section (everything from first ## up to the next ##)
  const changelogText = await Bun.file(CONFIG.changelogPath).text();
  const sections = changelogText.split(/\r?\n##\s+/);
  
  if (sections.length < 2) {
    throw new Error(`Could not find any '## ' entries in ${CONFIG.changelogPath}`);
  }

  // sections[0] is "# Changelog", sections[1] is the latest entry title + all its content
  const notes = `## ${sections[1].trim()}`;

  console.log(`🚀 Publishing ${tag} via GitHub CLI...`);
  console.log(`\n--- Release Notes Preview ---\n${notes}\n-----------------------------\n`);

  await $`gh release create ${tag} ${CONFIG.debugApkPath} --title "Release ${version}" --notes ${notes} --generate-notes`;

  console.log("🎉 Done!");
}

main().catch((err) => {
  console.error("❌ Error:", err.message);
  process.exit(1);
});