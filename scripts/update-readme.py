#!/usr/bin/env python3
"""Actualiza la sección automática de novedades en README.md con cada compilación."""

import argparse
import datetime as dt
import pathlib
import re
import subprocess

START_MARKER = "<!-- AUTO-UPDATE:START -->"
END_MARKER = "<!-- AUTO-UPDATE:END -->"


def run_git(*args: str) -> str:
    res = subprocess.run(["git", *args], capture_output=True, text=True, check=False)
    return res.stdout.strip() if res.returncode == 0 else ""


def get_latest_tag() -> str:
    tags = run_git("tag", "-l", "v*", "--sort=-v:refname").splitlines()
    for tag in tags:
        if re.match(r"^v\d+\.\d+\.\d+$", tag.strip()):
            return tag.strip()
    return "v1.0.0"


def get_recent_commits(limit: int = 8) -> list[str]:
    raw = run_git(
        "log",
        "--no-merges",
        f"-n{limit * 2}",
        "--pretty=format:%h\t%ad\t%s",
        "--date=short",
    )
    items: list[str] = []
    for line in raw.splitlines():
        parts = line.split("\t", 2)
        if len(parts) != 3:
            continue
        sha, date_str, subject = parts
        if "[skip ci]" in subject or subject.lower().startswith("docs: actualizar readme"):
            continue
        items.append(f"- `{date_str}` · {subject} (`{sha}`)")
        if len(items) >= limit:
            break
    return items


def build_section(tag: str, event: str, repo: str, commits: list[str]) -> str:
    now = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
    trigger = {
        "workflow_dispatch": "Manual (`workflow_dispatch`)",
        "push": "Automática (`push` a `main`)",
    }.get(event, f"Automática (`{event}`)" if event else "Manual / local")

    lines = [
        START_MARKER,
        "## Novedades y última compilación",
        "",
        "| Campo | Detalle |",
        "| --- | --- |",
        f"| **Última versión** | `{tag}` |",
        f"| **Última actualización** | {now} |",
        f"| **Origen de compilación** | {trigger} |",
    ]
    if repo:
        lines.append(
            f"| **Descargas** | [Releases de {repo}](https://github.com/{repo}/releases/latest) |"
        )
    lines.extend(["", "### Cambios recientes", ""])
    if commits:
        lines.extend(commits)
    else:
        lines.append("- Sin commits recientes registrados.")
    lines.extend(["", END_MARKER])
    return "\n".join(lines)


def update_readme(readme_path: pathlib.Path, block: str) -> None:
    if readme_path.exists():
        content = readme_path.read_text(encoding="utf-8")
    else:
        content = f"# {readme_path.parent.name}\n\n"

    if START_MARKER in content and END_MARKER in content:
        pattern = re.compile(
            re.escape(START_MARKER) + r".*?" + re.escape(END_MARKER),
            re.DOTALL,
        )
        new_content = pattern.sub(block, content, count=1)
    else:
        sep = "\n\n---\n\n" if content.strip() else ""
        new_content = content.rstrip() + sep + block + "\n"

    readme_path.write_text(new_content, encoding="utf-8")


def main() -> None:
    parser = argparse.ArgumentParser(description="Actualiza README.md con novedades de compilación.")
    parser.add_argument("--tag", default="", help="Tag de versión (ej. v1.2.3)")
    parser.add_argument("--event", default="", help="Evento de GitHub Actions (push, workflow_dispatch)")
    parser.add_argument("--repo", default="", help="Repositorio owner/name")
    parser.add_argument("--readme", default="README.md", help="Ruta al archivo README.md")
    parser.add_argument("--limit", type=int, default=8, help="Número máximo de commits a mostrar")
    args = parser.parse_args()

    tag = args.tag.strip() or get_latest_tag()
    commits = get_recent_commits(args.limit)
    block = build_section(tag, args.event.strip(), args.repo.strip(), commits)
    update_readme(pathlib.Path(args.readme), block)


if __name__ == "__main__":
    main()
