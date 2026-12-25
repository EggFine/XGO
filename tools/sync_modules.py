"""Mirror a verified XGO release using gh auth locally or a scoped token in Actions."""
import base64
import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

from release import APP, REPO, run, sha256, verify

TARGET = "Xposed-Modules-Repo/" + APP
SOURCE = "https://github.com/" + REPO


def metadata():
    # Only public module metadata belongs in the LSPosed repository.
    files = {
        "README.md": Path("docs/modules-repo.md").read_text(encoding="utf-8"),
        "SUMMARY": ("面向 Android 版 X（Twitter）的 LSPosed 客制化模块\n"
                    "LSPosed customization module for X (Twitter) on Android\n"),
        "SOURCE_URL": SOURCE + "\n",
    }
    for name, content in files.items():
        url = f"repos/{TARGET}/contents/{name}"
        result = subprocess.run(["gh", "api", url], capture_output=True, encoding="utf-8")
        data = {"message": f"Update {name} for XGO",
                "content": base64.b64encode(content.encode()).decode()}
        if result.returncode == 0:
            old = json.loads(result.stdout)
            if base64.b64decode(old["content"]) == content.encode():
                continue
            data["sha"] = old["sha"]
        elif "HTTP 404" not in result.stderr:
            raise SystemExit(result.stderr)
        run("gh", "api", "-X", "PUT", url, "--input", "-", "--silent", input=json.dumps(data))
        print(f"Updated {name}")


def sync(tag):
    if not re.fullmatch(r"v\d+\.\d+\.\d+(?:-(?:canary|alpha|beta|rc))?", tag):
        raise SystemExit("Expected an XGO release tag such as v0.1.0-canary")
    source_env = os.environ.copy()
    if token := source_env.pop("SOURCE_TOKEN", ""):
        source_env["GH_TOKEN"] = token
    release = json.loads(run("gh", "release", "view", tag, "-R", REPO,
                             "--json", "name,body,isDraft,url", env=source_env))
    title = release["name"]
    match = re.fullmatch(r"(?:(Canary|Alpha|Beta|RC) )?(\d+\.\d+\.\d+)", title)
    if release["isDraft"] or not match or tag != "v" + match[2] + ("-" + match[1].lower() if match[1] else ""):
        raise SystemExit("Expected a published XGO release matching the requested tag")
    with tempfile.TemporaryDirectory() as tmp:
        apk = Path(tmp) / ("XGO-" + title.replace(" ", "-") + ".apk")
        checksum = apk.with_suffix(".apk.sha256")
        run("gh", "release", "download", tag, "-R", REPO, "-D", tmp,
            "-p", apk.name, "-p", checksum.name, env=source_env)
        digest = sha256(apk)
        if checksum.read_text(encoding="ascii").split() != [digest, apk.name]:
            raise SystemExit("Source APK checksum mismatch")
        name, code = verify(apk)
        if name != title:
            raise SystemExit("Release title does not match the signed APK")
        module_tag = code + "-" + name.replace(" ", "_")
        print(f"Verified {module_tag} SHA-256 {digest}", flush=True)
        metadata()
        # The modules index uses ordinary releases, including for Canary builds.
        existing = run("gh", "release", "list", "-R", TARGET, "--limit", "1000",
                       "--json", "tagName", "--jq", ".[].tagName").splitlines()
        if module_tag not in existing:
            if any(t.startswith(code + "-") for t in existing):
                raise SystemExit("A different release already uses this versionCode")
            notes = Path(tmp) / "notes.md"
            notes.write_text(release["body"] + f"\n\n[GitHub Release]({release['url']})\n", encoding="utf-8")
            print(run("gh", "release", "create", module_tag, str(apk), "-R", TARGET, "--target", "main",
                      "--title", name, "--notes-file", str(notes)))
        # Never replace an existing APK. Re-runs also verify the already published bytes.
        mirror = Path(tmp) / "mirror"
        mirror.mkdir()
        run("gh", "release", "download", module_tag, "-R", TARGET, "-p", "*.apk", "-D", str(mirror))
        copies = list(mirror.glob("*.apk"))
        if len(copies) != 1 or sha256(copies[0]) != digest:
            raise SystemExit("LSPosed APK mismatch. No existing asset was overwritten.")
        print(f"https://github.com/{TARGET}/releases/tag/{module_tag} verified")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: python tools/sync_modules.py v0.1.0-canary | --metadata-only")
    if sys.argv[1] == "--metadata-only":
        metadata()
    else:
        sync(sys.argv[1])
