"""The stops on the roadmap: phases, releases, start, red light and finish.

Phase status comes from docs/core/06-ROADMAP.md and release dates from docs/releases. The public wording is in
roadmap.json: "hide" keeps a phase off the page, x.y.0 is a checkpoint, and every other release is a pit stop.
"""
import html
import re

MARKS = {"✅": "ok", "🟡": "on", "⬜": "to", "❌": None}
WORDS = {"ok": ("Selesai", "Done"), "on": ("Sedang dikerjakan", "In progress")}
MONTHS = (("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember"),
          ("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"))
NOTES = "https://github.com/wahyurama-creator/Ridecomp/releases/tag/v"
IDEAS = "https://github.com/wahyurama-creator/Ridecomp/issues"


def both(pair):
    if pair[0] == pair[1]:
        return html.escape(pair[0], False)
    return "".join(f'<span lang="{l}">{html.escape(t, False)}</span>' for l, t in zip(("id", "en"), pair))


def day(iso, short=False):
    y, m, d = map(int, iso.split("-"))
    return tuple(f"{d} {names[m - 1][:3]}" if short else f"{d} {names[m - 1]} {y}" for names in MONTHS)


def stop(kind, face, over, title, text, extra=""):
    return (f'<li class="fz-{kind}"><button type="button">{face}</button>{extra}'
            f'<div class="fz-t"><p>{over}</p><h3>{title}</h3>{text}</div></li>')


def build(docs, data):
    """returns the legend and the list items"""
    releases, begun = data["releases"], data["begun"]
    notes = {f.stem.split("NOTES-")[1]: re.search(r"Tanggal:\*\* (\S+)", f.read_text())[1] for f in docs.glob("releases/RELEASE-NOTES-*.md")}
    state = {}
    for row in re.findall(r"^\| ([\d, ]+) \|(.+)$", (docs / "core/06-ROADMAP.md").read_text(), re.M):
        mark = next(m for m in MARKS if m in row[1])
        for n in row[0].split(","):
            state[int(n)] = MARKS[mark]
    state = {n: s for n, s in state.items() if s}
    words = {w["n"]: w for w in data["phases"]}
    if set(state) != set(words):
        raise SystemExit(f"roadmap.json and 06-ROADMAP.md differ: {set(state) ^ set(words)}")
    if set(notes) != {r["v"] for r in releases}:
        raise SystemExit(f"roadmap.json and docs/releases differ: {set(notes) ^ {r['v'] for r in releases}}")
    words = {n: w for n, w in words.items() if not w.get("hide")}
    state = {n: state[n] for n in words}
    shipped = [n for r in releases for n in r["phases"]]
    if any(state[n] != "ok" for n in shipped) or len(shipped) != len(set(shipped)):
        raise SystemExit("roadmap.json names a phase twice, or one that is not finished")
    running = [n for n in words if state[n] == "on"]
    here = (running or shipped)[-1]

    def phase(n):
        w, s = words[n], state[n]
        when = w["when"] if s == "to" else WORDS[s]
        name = both((w["id"][0], w["en"][0]))
        rider = '<img class="fz-b" src="img/rider-s.webp" width="360" height="346" alt="" loading="lazy">' if n == here else ""
        return stop(s, f"<b><i>{n}</i></b>{name if name[0] == '<' else f'<span>{name}</span>'}",
                    both((f"Fase {n}: {when[0].lower()}", f"Phase {n}: {when[1].lower()}")), name, f'<p>{both((w["id"][1], w["en"][1]))}</p>', rider)

    def link(v):
        return f'<a href="{NOTES}{v}">{both((f"Catatan rilis {v}", f"Release notes {v}"))}</a>'

    out = [stop("go", f'<b><em>{"<s></s>" * 5}</em><i></i></b><span>Start</span>', both(day(begun)), "Start",
                f'<p>{both(("Pengerjaan RideComp dimulai.", "Work on RideComp began."))}</p>')]
    pits = []

    def leave_pit():
        if not pits:
            return
        first, last = pits[0]["v"], pits[-1]["v"]
        label = first if first == last else f"{first}–<wbr>{last}"
        text = "".join(f'<p><b>{r["v"]}</b> {both((r["id"], r["en"]))} {link(r["v"])}</p>' for r in pits)
        out.append(stop("pit", f'<b></b><u><i></i>PIT</u><strong>{label}</strong>', f"Pit stop: {both(day(notes[last]))}", label, text))
        pits.clear()

    for r in releases:
        if r["phases"]:
            leave_pit()
        out += map(phase, r["phases"])
        if not r["v"].endswith(".0"):
            pits.append(r)
            continue
        leave_pit()
        out.append(stop("rel", f'<b><i></i></b><strong>{r["v"]}</strong><small>{both(day(notes[r["v"]], True))}</small>',
                        both(tuple(f"{a}: {d}" for a, d in zip(("Checkpoint", "Checkpoint"), day(notes[r["v"]])))), r["v"],
                        f'<p>{both((r["id"], r["en"]))} {link(r["v"])}</p>'))
    leave_pit()
    out += [phase(n) for n in words if state[n] == "ok" and n not in shipped]
    out += map(phase, running)
    out.append(stop("red", f'<b><i></i></b>{both(("Lampu merah", "Red light"))}', both(("Jalan di depan belum dibuka", "The road ahead is not open yet")),
                    both(("Lampu merah", "Red light")), f'<p>{both(("Fase setelah ini belum mulai dikerjakan. Lampunya hijau begitu pengerjaannya dimulai.", "Work on the next phases has not started. The light turns green when it does."))}</p>'))
    out += [phase(n) for n in words if state[n] == "to"]
    out.append(stop("to fz-end", f'<b><em>{both(("Finis", "Finish"))}</em><i></i></b>{both(("Belum ada garis finis", "No finish line yet"))}', both(("Ujung rencana saat ini", "The end of the plan for now")),
                    both(("Belum ada garis finis", "No finish line yet")), f'<p>{both(("Rencana baru masih bisa bertambah. Punya ide fitur?", "New plans can still be added. Have an idea for a feature?"))} <a href="{IDEAS}">{both(("Tulis di GitHub", "Post it on GitHub"))}</a></p>'))

    n = {s: sum(v == s for v in state.values()) for s in ("ok", "on", "to")}
    n["rel"] = sum(r["v"].endswith(".0") for r in releases)
    n["pit"] = len(releases) - n["rel"]
    legend = "".join(f'<li class="fz-{s}">{both((f"{n[s]} {a}", f"{n[s]} {b}"))}</li>' for s, a, b in
                     (("ok", "fase selesai", "phases done"), ("on", "dikerjakan", "in progress"), ("to", "akan datang", "to come"),
                      ("rel", "rilis utama", "main releases"), ("pit", "rilis kecil", "small releases")) if n[s])
    return legend, "".join(out)
