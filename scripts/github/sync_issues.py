"""Bring the GitHub issues in line with scripts/github/issues.json after a re-plan (ADR-005, 07.12.2026).

    python scripts/github/sync_issues.py <owner>/<repo>                 # dry run: prints the plan, changes nothing
    python scripts/github/sync_issues.py <owner>/<repo> --apply --pr N  # applies it; N = the PR with the re-plan

Matching is by exact title, as in create_issues.py. With --apply, in this order:
  1. creates the labels that issues.json uses and GitHub lacks (area:bid, area:live);
  2. sets the milestone descriptions from setup.sh;
  3. creates the issues of issues.json that do not exist yet;
  4. updates body, labels and milestone of the open issues whose title is in issues.json (the US-xx stories);
  5. closes as "not planned", with a comment, every open issue whose title is no longer in issues.json;
  6. closes the open milestones that no issue of issues.json uses any more (S0-S2).
Afterwards: bash scripts/github/assign-issues.sh (the new issues have no assignee).
Pauses ~1 s between writes to stay under GitHub's secondary rate limits (80 writes/min).
"""
import json
import pathlib
import re
import subprocess
import sys
import time

HERE = pathlib.Path(__file__).resolve().parent
BLOB = "https://github.com/seba-dvd/live-auction-app/blob/develop/"
RE_MILESTONE = re.compile(r'^create_milestone "(?P<title>[^"]+)" "[^"]+" "(?P<description>[^"]+)"', re.MULTILINE)
RE_OWNER = re.compile(r"^\[(?P<owner>[DMKAR])-S\d-\d{2}\]")


def gh(*args: str, stdin: str | None = None) -> str:
    result = subprocess.run(["gh", *args], input=stdin, capture_output=True, text=True, encoding="utf-8")
    if result.returncode != 0:
        raise RuntimeError(f"gh {' '.join(args)} failed: {result.stderr.strip()}")
    return result.stdout


def write(method: str, path: str, payload: dict) -> None:
    gh("api", path, "-X", method, "--input", "-", stdin=json.dumps(payload, ensure_ascii=False))
    time.sleep(1.1)


def close_comment(title: str, pr: int) -> str:
    m = RE_OWNER.match(title)
    guide = (f" Ghidul tău cu sarcinile noi: [docs/team/{m['owner']}.md]"
             f"({BLOB}docs/team/{m['owner']}.md#6-plan-pe-sprinturi).") if m else ""
    return ("Închis la replanificarea din 07.12.2026: arhitectura s-a redus la api-gateway + user-service + "
            f"auction-service ([ADR-005]({BLOB}docs/decisions/ADR-005-arhitectura-simplificata.md), #{pr}), "
            "iar sprinturile S3–S4 au primit sarcini noi. Ce rămâne de făcut din acest issue e acoperit de ele."
            + guide)


def main(repo: str, apply: bool, pr: int | None) -> None:
    desired = json.loads((HERE / "issues.json").read_text(encoding="utf-8"))
    by_title = {i["title"]: i for i in desired}
    current = json.loads(gh("issue", "list", "-R", repo, "--state", "all", "--limit", "1000",
                            "--json", "number,title,state,body,labels,milestone"))
    current_titles = {i["title"] for i in current}
    labels = set(json.loads(gh("label", "list", "-R", repo, "--limit", "500", "--json", "name", "--jq", "[.[].name]")))
    milestones = json.loads(gh("api", f"repos/{repo}/milestones?state=all&per_page=100",
                               "--jq", "[.[] | {number, title, state, description}]"))
    ms_number = {m["title"]: m["number"] for m in milestones}
    setup_ms = {m["title"]: m["description"] for m in RE_MILESTONE.finditer((HERE / "setup.sh").read_text(encoding="utf-8"))}

    new_labels = sorted({label for i in desired for label in i["labels"]} - labels)
    ms_to_describe = [m for m in milestones if m["title"] in setup_ms and m["description"] != setup_ms[m["title"]]]
    to_create = [i for i in desired if i["title"] not in current_titles]
    to_update, to_close = [], []
    for issue in (i for i in current if i["state"] == "OPEN"):
        want = by_title.get(issue["title"])
        if want is None:
            to_close.append(issue)
            continue
        have = (issue["body"].strip(), sorted(label["name"] for label in issue["labels"]),
                (issue["milestone"] or {}).get("title"))
        if have != (want["body"].strip(), sorted(want["labels"]), want.get("milestone")):
            to_update.append((issue, want))
    used_ms = {i.get("milestone") for i in desired}
    ms_to_close = [m for m in milestones if m["state"] == "open" and m["title"] not in used_ms]

    print(f"labels to create:        {len(new_labels)} {new_labels}")
    print(f"milestones to describe:  {len(ms_to_describe)} {[m['title'] for m in ms_to_describe]}")
    print(f"issues to create:        {len(to_create)}")
    print(f"issues to update:        {len(to_update)} {[i['title'].split(']')[0] + ']' for i, _ in to_update]}")
    print(f"issues to close:         {len(to_close)} (not planned)")
    print(f"milestones to close:     {len(ms_to_close)} {[m['title'] for m in ms_to_close]}")
    print(f"open afterwards:         {len(desired)} (issues.json)")
    if not apply:
        print("\ndry run: nothing changed. Re-run with --apply --pr <N> to apply.")
        return

    for name in new_labels:
        gh("label", "create", name, "-R", repo, "--color", "1d76db", "--description", f"Area: {name.split(':')[1]}")
        print(f"  label {name} created")
    for m in ms_to_describe:
        write("PATCH", f"repos/{repo}/milestones/{m['number']}", {"description": setup_ms[m["title"]]})
        print(f"  milestone {m['title']} described")
    for issue in to_create:
        payload = {"title": issue["title"], "body": issue["body"], "labels": issue["labels"]}
        if issue.get("milestone") in ms_number:
            payload["milestone"] = ms_number[issue["milestone"]]
        write("POST", f"repos/{repo}/issues", payload)
        print(f"  created {issue['title']}")
    for issue, want in to_update:
        write("PATCH", f"repos/{repo}/issues/{issue['number']}",
              {"body": want["body"], "labels": want["labels"], "milestone": ms_number.get(want.get("milestone"))})
        print(f"  updated #{issue['number']} {issue['title']}")
    for issue in to_close:
        write("POST", f"repos/{repo}/issues/{issue['number']}/comments", {"body": close_comment(issue["title"], pr)})
        write("PATCH", f"repos/{repo}/issues/{issue['number']}", {"state": "closed", "state_reason": "not_planned"})
        print(f"  closed #{issue['number']} {issue['title']}")
    for m in ms_to_close:
        write("PATCH", f"repos/{repo}/milestones/{m['number']}", {"state": "closed"})
        print(f"  milestone {m['title']} closed")
    print(f"done: {len(to_create)} created, {len(to_update)} updated, {len(to_close)} closed")


if __name__ == "__main__":
    args = sys.argv[1:]
    apply = "--apply" in args
    pr = int(args[args.index("--pr") + 1]) if "--pr" in args else None
    positional = [a for a in args if not a.startswith("--") and a != str(pr)]
    if len(positional) != 1 or (apply and pr is None):
        sys.exit(__doc__)
    main(positional[0], apply, pr)
