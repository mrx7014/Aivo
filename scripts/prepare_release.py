#!/usr/bin/env python3
"""Prepare an Aivo release: sync version across source/docs, update CHANGELOG.md, and render release notes."""

from __future__ import annotations

import argparse
import datetime as dt
import pathlib
import re
import subprocess
import sys

UNRELEASED_PLACEHOLDER = "- _No unreleased changes yet._"
SEMVER_RE = re.compile(r"^[0-9]+\.[0-9]+(?:\.[0-9]+)?(?:[-+][0-9A-Za-z.\-]+)?$")
SECTION_HEADING_RE = re.compile(r"^## \[([^\]]+)\]([^\n]*)\n?", re.M)
PLACEHOLDER_LINE_RE = re.compile(
    r"^\s*(?:[-*]\s+)?_?No unreleased changes yet\.?_?\s*$", re.I
)
APK_NAME_RE = re.compile(
    r"Aivo-v[0-9A-Za-z._+\-]+-(arm64-v8a|armeabi-v7a|x86_64|universal)\.apk"
)
APP_VERSION_RE = re.compile(r'(val\s+appVersionName\s*=\s*")([^"]+)(")')
VERSION_CODE_RE = re.compile(r"(\bversionCode\s*=\s*)(\d+)")
ISSUE_TEMPLATE_VER_RE = re.compile(
    r"(placeholder:\s*e\.g\.\s*)[0-9]+\.[0-9]+[^\s]*"
)
AUTOMATED_COMMIT_RE = re.compile(
    r"(\[skip ci\]|^chore\(badges\):|^chore\(release\):|^Merge\b)", re.I
)


def read_gradle_version(gradle_path: pathlib.Path) -> tuple[str, int]:
    text = gradle_path.read_text(encoding="utf-8")
    ver_match = APP_VERSION_RE.search(text)
    code_match = VERSION_CODE_RE.search(text)
    if not ver_match or not code_match:
        raise ValueError(
            f"Could not find appVersionName or versionCode in {gradle_path}"
        )
    return ver_match.group(2).strip(), int(code_match.group(2))


def normalize_version(raw: str, fallback_ver: str) -> tuple[str, str]:
    candidate = raw.strip() if raw else fallback_ver.strip()
    clean = candidate.lstrip("vV")
    if not clean or not SEMVER_RE.match(clean):
        raise ValueError(
            f"Invalid version '{raw}'. Expected semantic version like '1.2.0' or 'v1.2.0'."
        )
    return clean, f"v{clean}"


def update_gradle_file(
    gradle_path: pathlib.Path,
    clean_ver: str,
    explicit_code: int | None,
) -> tuple[int, bool]:
    text = gradle_path.read_text(encoding="utf-8")
    old_ver, old_code = read_gradle_version(gradle_path)

    if explicit_code is not None:
        if explicit_code < 1:
            raise ValueError("version_code must be >= 1")
        new_code = explicit_code
    elif clean_ver != old_ver:
        new_code = old_code + 1
    else:
        new_code = old_code

    updated = APP_VERSION_RE.sub(rf"\g<1>{clean_ver}\g<3>", text, count=1)
    updated = VERSION_CODE_RE.sub(rf"\g<1>{new_code}", updated, count=1)

    changed = updated != text
    if changed:
        gradle_path.write_text(updated, encoding="utf-8")
    return new_code, changed


def update_pattern_file(
    path: pathlib.Path, pattern: re.Pattern[str], replacement: str
) -> bool:
    if not path.exists():
        return False
    text = path.read_text(encoding="utf-8")
    updated = pattern.sub(replacement, text)
    if updated != text:
        path.write_text(updated, encoding="utf-8")
        return True
    return False


def strip_placeholder(body: str) -> str:
    kept: list[str] = []
    for line in body.splitlines():
        if PLACEHOLDER_LINE_RE.match(line):
            continue
        kept.append(line.rstrip())
    return "\n".join(kept).strip()


def normalize_extra_notes(raw_notes: str) -> str:
    if not raw_notes or not raw_notes.strip():
        return ""
    expanded = raw_notes.replace("\\n", "\n")
    lines: list[str] = []
    for raw_line in expanded.splitlines():
        stripped = raw_line.strip()
        if not stripped:
            continue
        if stripped.startswith(("- ", "* ", "#")):
            lines.append(stripped)
        else:
            lines.append(f"- {stripped}")
    return "\n".join(lines).strip()


def collect_git_commits(repo_root: pathlib.Path, current_tag: str) -> str:
    try:
        tags_proc = subprocess.run(
            ["git", "tag", "--list", "v*", "--sort=-creatordate"],
            cwd=repo_root,
            capture_output=True,
            text=True,
            check=False,
        )
        prev_tag = ""
        if tags_proc.returncode == 0:
            for candidate in tags_proc.stdout.splitlines():
                t = candidate.strip()
                if t and t != current_tag:
                    prev_tag = t
                    break

        rev_range = f"{prev_tag}..HEAD" if prev_tag else "HEAD"
        cmd = ["git", "log", rev_range, "--no-merges", "--pretty=format:%s"]
        if not prev_tag:
            cmd.insert(2, "-n")
            cmd.insert(3, "15")

        log_proc = subprocess.run(
            cmd,
            cwd=repo_root,
            capture_output=True,
            text=True,
            check=False,
        )
        if log_proc.returncode != 0:
            return ""

        bullets: list[str] = []
        seen: set[str] = set()
        for line in log_proc.stdout.splitlines():
            subject = line.strip()
            if not subject or AUTOMATED_COMMIT_RE.search(subject):
                continue
            if subject not in seen:
                seen.add(subject)
                bullets.append(f"- {subject}")
        return "\n".join(bullets)
    except OSError:
        return ""


def merge_markdown_entries(base_text: str, extra_text: str) -> str:
    if not base_text:
        return extra_text
    if not extra_text:
        return base_text

    existing_lines = {line.strip() for line in base_text.splitlines() if line.strip()}
    additions = [
        line
        for line in extra_text.splitlines()
        if line.strip() and line.strip() not in existing_lines
    ]
    if not additions:
        return base_text
    return base_text.rstrip() + "\n" + "\n".join(additions)


def format_section_body(entries: str) -> str:
    cleaned = entries.strip()
    if not cleaned:
        return "### Highlights\n- Maintenance updates and build improvements."
    if cleaned.startswith("### "):
        return cleaned
    return f"### Highlights\n{cleaned}"


def find_sections(text: str) -> list[dict[str, object]]:
    matches = list(SECTION_HEADING_RE.finditer(text))
    sections: list[dict[str, object]] = []
    for idx, m in enumerate(matches):
        body_start = m.end()
        section_end = matches[idx + 1].start() if idx + 1 < len(matches) else len(text)
        sections.append(
            {
                "name": m.group(1).strip(),
                "suffix": m.group(2),
                "start": m.start(),
                "body_start": body_start,
                "end": section_end,
                "body": text[body_start:section_end],
            }
        )
    return sections


def sync_changelog(
    changelog_path: pathlib.Path,
    repo_root: pathlib.Path,
    clean_ver: str,
    tag: str,
    release_date: str,
    extra_notes_raw: str,
    update_file: bool,
) -> tuple[str, bool]:
    extra_notes = normalize_extra_notes(extra_notes_raw)

    if not changelog_path.exists():
        entries = extra_notes or collect_git_commits(repo_root, tag)
        section_body = format_section_body(entries)
        if update_file:
            content = (
                "# Changelog\n\n"
                "All notable changes to **Aivo** are documented in this file.\n\n"
                "The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), "
                "and this project adheres to [Semantic Versioning](https://semver.org/).\n\n"
                "## [Unreleased]\n\n"
                f"{UNRELEASED_PLACEHOLDER}\n\n"
                f"## [{clean_ver}] - {release_date}\n\n"
                f"{section_body}\n"
            )
            changelog_path.write_text(content, encoding="utf-8")
            return section_body, True
        return section_body, False

    original = changelog_path.read_text(encoding="utf-8")
    sections = find_sections(original)
    by_name = {str(s["name"]): s for s in sections}

    unreleased_sec = by_name.get("Unreleased")
    target_sec = by_name.get(clean_ver)

    unreleased_entries = (
        strip_placeholder(str(unreleased_sec["body"])) if unreleased_sec else ""
    )
    combined_new = merge_markdown_entries(unreleased_entries, extra_notes)

    if not update_file:
        if target_sec:
            existing_body = str(target_sec["body"]).strip()
            merged = merge_markdown_entries(existing_body, combined_new)
            return merged or format_section_body(""), False
        entries = combined_new or collect_git_commits(repo_root, tag)
        return format_section_body(entries), False

    updated = original

    if target_sec is not None:
        existing_body = str(target_sec["body"]).strip()
        if combined_new:
            new_target_body = merge_markdown_entries(existing_body, combined_new)
            # Re-render the target section with updated date and merged entries
            # Also reset Unreleased section back to placeholder
            t_start = int(target_sec["start"])
            t_end = int(target_sec["end"])
            replacement_target = (
                f"## [{clean_ver}] - {release_date}\n\n{new_target_body.strip()}\n\n"
                if t_end < len(original)
                else f"## [{clean_ver}] - {release_date}\n\n{new_target_body.strip()}\n"
            )
            updated = original[:t_start] + replacement_target + original[t_end:]

            if unreleased_sec is not None:
                # Re-locate Unreleased in updated text
                u_sections = find_sections(updated)
                u_sec = next((s for s in u_sections if s["name"] == "Unreleased"), None)
                if u_sec is not None:
                    u_start = int(u_sec["start"])
                    u_end = int(u_sec["end"])
                    replacement_unreleased = (
                        f"## [Unreleased]\n\n{UNRELEASED_PLACEHOLDER}\n\n"
                    )
                    updated = (
                        updated[:u_start] + replacement_unreleased + updated[u_end:]
                    )
            final_body = new_target_body.strip()
        else:
            final_body = existing_body
    else:
        entries = combined_new or collect_git_commits(repo_root, tag)
        section_body = format_section_body(entries)
        new_block = f"## [{clean_ver}] - {release_date}\n\n{section_body}\n\n"

        if unreleased_sec is not None:
            u_start = int(unreleased_sec["start"])
            u_end = int(unreleased_sec["end"])
            suffix = original[u_end:]
            if not suffix.strip():
                new_block = new_block.rstrip("\n") + "\n"
            updated = (
                original[:u_start]
                + f"## [Unreleased]\n\n{UNRELEASED_PLACEHOLDER}\n\n"
                + new_block
                + suffix
            )
        elif sections:
            first_start = int(sections[0]["start"])
            updated = (
                original[:first_start]
                + f"## [Unreleased]\n\n{UNRELEASED_PLACEHOLDER}\n\n"
                + new_block
                + original[first_start:]
            )
        else:
            updated = (
                original.rstrip()
                + f"\n\n## [Unreleased]\n\n{UNRELEASED_PLACEHOLDER}\n\n"
                + new_block.rstrip("\n")
                + "\n"
            )
        final_body = section_body

    updated = updated.rstrip() + "\n"
    changed = updated != original
    if changed:
        changelog_path.write_text(updated, encoding="utf-8")
    return final_body, changed


def render_release_notes(
    repo: str, tag: str, version_code: int, changelog_body: str
) -> str:
    body = changelog_body.strip()
    if not body:
        changes_block = "### What's New\n- Maintenance updates and build improvements."
    elif body.startswith("### "):
        changes_block = body
    else:
        changes_block = f"### What's New\n{body}"

    return (
        '<div align="center">\n'
        "  <picture>\n"
        f'    <source media="(prefers-color-scheme: dark)" srcset="https://github.com/{repo}/blob/main/docs/banner-dark.svg?raw=true">\n'
        f'    <img alt="Aivo {tag}" src="https://github.com/{repo}/blob/main/docs/banner-light.svg?raw=true" width="100%">\n'
        "  </picture>\n"
        "</div>\n\n"
        f"**Aivo {tag}** *(build {version_code})* — A calm, privacy-first native Android AI chat client "
        "built with Jetpack Compose and Material 3 Expressive, with full Arabic (RTL) & English support.\n\n"
        f"{changes_block}\n\n"
        "### Which APK should I download?\n"
        "| Device | File |\n"
        "| :--- | :--- |\n"
        f"| Most modern 64-bit phones *(recommended)* | `Aivo-{tag}-arm64-v8a.apk` |\n"
        f"| Older 32-bit ARM phones | `Aivo-{tag}-armeabi-v7a.apk` |\n"
        f"| Chromebooks & x86_64 emulators | `Aivo-{tag}-x86_64.apk` |\n"
        f"| Any device (all ABIs included) | `Aivo-{tag}-universal.apk` |\n\n"
        f"> Full history in [CHANGELOG.md](https://github.com/{repo}/blob/main/CHANGELOG.md) "
        "· Verify integrity with `checksums.txt`.\n"
    )


def main() -> int:
    parser = argparse.ArgumentParser(description="Prepare Aivo release metadata & files")
    parser.add_argument("--repo-root", default=".", help="Path to git repository root")
    parser.add_argument(
        "--version", default="", help="Requested release version or tag (e.g. v1.2.0)"
    )
    parser.add_argument(
        "--version-code",
        default="",
        help="Optional explicit Android versionCode (blank = auto-increment on version change)",
    )
    parser.add_argument(
        "--update-files",
        action="store_true",
        help="Update app/build.gradle.kts, CHANGELOG.md, READMEs, and issue template",
    )
    parser.add_argument(
        "--release-notes",
        default="",
        help="Optional extra release notes to include in CHANGELOG.md and Release Notes",
    )
    parser.add_argument(
        "--notes-out",
        default="",
        help="Optional output file path for formatted GitHub Release notes",
    )
    parser.add_argument(
        "--github-repo",
        default="MRX7014/Aivo",
        help="GitHub repository slug (owner/repo)",
    )
    parser.add_argument(
        "--github-output",
        default="",
        help="Optional path to $GITHUB_OUTPUT file",
    )
    parser.add_argument(
        "--date",
        default=dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%d"),
        help="Release date (YYYY-MM-DD)",
    )
    args = parser.parse_args()

    repo_root = pathlib.Path(args.repo_root).resolve()
    gradle_path = repo_root / "app" / "build.gradle.kts"
    changelog_path = repo_root / "CHANGELOG.md"

    old_ver, old_code = read_gradle_version(gradle_path)
    clean_ver, tag = normalize_version(args.version, old_ver)

    explicit_code: int | None = None
    if args.version_code and args.version_code.strip():
        try:
            explicit_code = int(args.version_code.strip())
        except ValueError as exc:
            raise ValueError(
                f"Invalid version_code '{args.version_code}': must be a positive integer."
            ) from exc

    changed_files: list[str] = []

    if args.update_files:
        version_code, gradle_changed = update_gradle_file(
            gradle_path, clean_ver, explicit_code
        )
        if gradle_changed:
            changed_files.append("app/build.gradle.kts")

        for rel_readme in ("README.md", "README.ar.md"):
            if update_pattern_file(
                repo_root / rel_readme, APK_NAME_RE, rf"Aivo-{tag}-\1.apk"
            ):
                changed_files.append(rel_readme)

        issue_template = repo_root / ".github" / "ISSUE_TEMPLATE" / "bug_report.yml"
        if update_pattern_file(
            issue_template, ISSUE_TEMPLATE_VER_RE, rf"\g<1>{clean_ver}"
        ):
            changed_files.append(".github/ISSUE_TEMPLATE/bug_report.yml")
    else:
        version_code = explicit_code if explicit_code is not None else old_code

    changelog_body, changelog_changed = sync_changelog(
        changelog_path=changelog_path,
        repo_root=repo_root,
        clean_ver=clean_ver,
        tag=tag,
        release_date=args.date,
        extra_notes_raw=args.release_notes,
        update_file=args.update_files,
    )
    if changelog_changed:
        changed_files.append("CHANGELOG.md")

    if args.notes_out:
        notes_path = pathlib.Path(args.notes_out)
        if not notes_path.is_absolute():
            notes_path = repo_root / notes_path
        notes_text = render_release_notes(
            repo=args.github_repo,
            tag=tag,
            version_code=version_code,
            changelog_body=changelog_body,
        )
        notes_path.write_text(notes_text, encoding="utf-8")

    print(
        f"Prepared release: tag={tag}, version={clean_ver}, versionCode={version_code}, "
        f"updated_files={changed_files or ['none']}"
    )

    if args.github_output:
        with open(args.github_output, "a", encoding="utf-8") as fh:
            fh.write(f"tag={tag}\n")
            fh.write(f"version={clean_ver}\n")
            fh.write(f"version_code={version_code}\n")
            fh.write(f"changed={'true' if changed_files else 'false'}\n")

    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Exception as err:
        print(f"ERROR: {err}", file=sys.stderr)
        sys.exit(1)
