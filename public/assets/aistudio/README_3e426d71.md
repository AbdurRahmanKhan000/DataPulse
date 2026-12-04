<div align="center">

# 🛡️ GitGuard

### An automated secret & credential scanner that stops sensitive data from ever reaching Git history — enforced at the developer's own machine, before a single byte leaves it.

![Python](https://img.shields.io/badge/Python-3.11%2B-3776AB?style=for-the-badge&logo=python&logoColor=white)
![CustomTkinter](https://img.shields.io/badge/GUI-CustomTkinter-1f6feb?style=for-the-badge)
![Git Hooks](https://img.shields.io/badge/Enforcement-Git%20Pre--Commit%20Hook-F05032?style=for-the-badge&logo=git&logoColor=white)
![DevSecOps](https://img.shields.io/badge/Practice-Shift--Left%20Security-2ea44f?style=for-the-badge)
![Zero Dependencies](https://img.shields.io/badge/Core%20Engine-Standard%20Library%20Only-yellow?style=for-the-badge)
![Platform](https://img.shields.io/badge/Platform-Windows-0078D6?style=for-the-badge&logo=windows&logoColor=white)

</div>

---

## 📋 Table of Contents

- [About The Project](#-about-the-project)
- [Why This Matters — The DevSecOps Case](#-why-this-matters--the-devsecops-case)
- [Key Features](#-key-features)
- [How It Works](#-how-it-works)
- [Detection Model](#-detection-model)
- [Tech Stack](#-tech-stack)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [Usage](#-usage)
- [Security Design Decisions](#-security-design-decisions)
- [Roadmap & Known Limitations](#-roadmap--known-limitations)
- [Disclaimer](#-disclaimer)
- [License](#-license)
- [Contact](#-contact)

---

## 🎯 About The Project

A leaked AWS key sitting in a public GitHub repo gets scraped by automated bots **within minutes** of the push — not hours, not days. By the time a developer notices and force-pushes a fix, the key has often already been used. Rewriting Git history doesn't help either: the secret already left the machine the moment `git push` completed, and it's sitting in caches, forks, and scraper databases that no `git revert` can reach.

**The only point in the entire pipeline where a secret can be stopped for free — before any damage is even possible — is the developer's own commit, on their own machine, before it ever reaches a remote.**

GitGuard is a local, offline, zero-telemetry Windows tool that enforces exactly that stopping point. It hooks directly into Git's own commit lifecycle via a `pre-commit` hook, scans only the files staged for that specific commit, and — if it finds a high-confidence secret pattern — blocks the commit outright before it's even created. No secret can enter Git history through a repository protected by GitGuard, because the commit that would have introduced it simply never completes.

It also ships a standalone GUI scanner for auditing arbitrary folders — old projects, downloaded code, a USB drive — independent of Git entirely, using multithreaded scanning across all available CPU cores.

---

## 🔐 Why This Matters — The DevSecOps Case

This project is a direct implementation of a core DevSecOps principle: **shift security left.**

| Traditional Approach | Shift-Left Approach (GitGuard) |
|---|---|
| Secrets are caught by a scanner running in CI/CD, *after* the push | Secrets are caught at commit time, *before* the push even exists |
| A leaked secret is already in Git history and needs rotation + history rewrite | The commit never completes — the secret never enters history at all |
| Detection depends on a remote service, network access, and CI pipeline uptime | Detection runs locally in milliseconds, with zero network dependency |
| Developers learn about the mistake from a failed pipeline, minutes or hours later | Developers get immediate, in-terminal feedback at the exact moment of the mistake |

This maps onto the same reasoning used by real-world tools in this space — **GitHub push protection, Gitleaks, TruffleHog, git-secrets** — all of which exist because the industry learned (repeatedly, expensively) that a secrets scanner bolted onto CI/CD is a *detective* control, not a *preventive* one. GitGuard is deliberately built as a **preventive control positioned at the earliest possible point in the software supply chain**: the local pre-commit hook.

It also demonstrates several concrete, transferable security-engineering concepts:

- **Fail-safe defaults** — a corrupted or missing configuration file resolves to *protection ON*, never silently OFF.
- **Defense that survives its own failure modes** — a single unreadable file, a deleted staged file, or a non-UTF-8 file never crashes the scanner or blocks unrelated commits.
- **Principle of least reliance** — the core detection engine (`scanner.py`) uses only Python's standard library (`re`, `os`, `sys`, `subprocess`, `json`) — no third-party dependency the enforcement engine's integrity relies on.
- **Explicit, honest threat-model boundaries** — documented below in [Security Design Decisions](#-security-design-decisions), rather than oversold as an unbypassable control.

---

## ✨ Key Features

| Module | What It Does |
|---|---|
| 🪝 **Git Pre-Commit Enforcement** | A shell hook triggers GitGuard automatically on every `git commit`, system-wide, across every drive — not just inside one project |
| ⚡ **Diff-Only Scanning** | Only files currently staged (`git diff --cached`) are scanned — not the entire repository — keeping the check fast enough to be invisible in normal workflow |
| 🧠 **High-Confidence Pattern Engine** | Pre-compiled regex detects AWS Access Keys & Secret Keys, GitHub Personal Access Tokens, Slack Tokens, generic API keys/tokens, and RSA/PGP/EC/OpenSSH private key blocks |
| 🚫 **Binary Bypass** | Executables, archives, images, audio/video, and compiled artifacts are skipped by extension before any file is even opened — language-agnostic, raw-UTF-8 scanning |
| 🖥️ **Live Dashboard (GUI)** | A dark-themed CustomTkinter control panel with a one-click global protection toggle and a full manual scanner |
| 📁 **Standalone Directory Scanner** | Scan *any* folder on the system — not just Git repositories — with results streamed live into a scrollable, color-coded results panel |
| 🧵 **Multithreaded Scan Engine** | Manual scans use `ThreadPoolExecutor` to parallelize file I/O and regex matching across every available CPU core |
| ⚙️ **Self-Healing Configuration** | `config.json` is written atomically and automatically repairs itself to a safe (protection-ON) default if it's ever missing or corrupted |
| 🔓 **Full Reversibility** | A dedicated uninstaller cleanly removes the global Git hook registration — nothing about this tool is a one-way door |

---

## 🔬 How It Works

```mermaid
flowchart LR
    A["👩‍💻 git commit"] --> B["🪝 hooks/pre-commit\n(triggered automatically)"]
    B --> C["⚙️ config_manager.py\nCheck protection state"]
    C -- "Paused" --> D["✅ Commit proceeds\n(GitGuard: Protection Paused)"]
    C -- "Active" --> E["📋 git diff --cached\n(staged files only)"]
    E --> F["🚫 Binary Extension\nBypass"]
    F --> G["🔍 scanner.py\nPre-compiled regex engine"]
    G -- "No match" --> H["✅ Commit proceeds"]
    G -- "Secret found" --> I["🛑 Commit BLOCKED\nFile + line number shown"]
```

The **manual scan path** (triggered from the GUI) is intentionally independent of Git entirely:

```mermaid
flowchart LR
    A["📁 Any folder selected\nvia GUI file dialog"] --> B["🌳 Recursive walk\n(skips .git, node_modules,\nvenv, build output)"]
    B --> C["🧵 ThreadPoolExecutor\n(parallel across CPU cores)"]
    C --> D["🔍 Same regex engine\nas the Git hook"]
    D --> E["🖥️ Live, color-coded\nresults in the GUI"]
```

Both paths share the exact same detection engine — a secret pattern that gets caught by the Git hook is guaranteed to also be caught by a manual scan, and vice versa.

---

## 🧩 Detection Model

GitGuard deliberately favors **precision over recall** — a pre-commit hook that produces false positives trains developers to reach for `git commit --no-verify`, which defeats the entire tool. Every pattern requires a structural signal, not just a keyword:

| Pattern | What Triggers It |
|---|---|
| AWS Access Key ID | `AKIA` / `ASIA` prefix + 16 uppercase-alphanumeric characters |
| AWS Secret Access Key | A variable name containing `secret` **adjacent to** a 40-character base64-like value |
| GitHub Token | Any of `ghp_`, `gho_`, `ghu_`, `ghs_`, `ghr_`, or `github_pat_` prefixes |
| Generic API Key / Token | A key/token/secret-named variable assigned a quoted 20+ character value |
| Private Key Block | A literal `-----BEGIN ... PRIVATE KEY-----` header |
| Slack Token | The `xoxb-` / `xoxp-` / `xoxa-` / `xoxr-` / `xoxs-` token family |

> A sentence like *"the key to success is hard work"* will **not** trigger a match — there's no structural marker, just an English word. This is a deliberate, tested design choice, not an oversight.

---

## 🛠️ Tech Stack

| Category | Technology | Role |
|---|---|---|
| **Language** | Python 3.11+ | Core implementation, both engine and GUI |
| **Detection Engine** | `re`, `os`, `sys`, `subprocess`, `json` (standard library only) | Pattern matching, staged-file discovery, config I/O — zero third-party dependency in the enforcement path |
| **GUI Framework** | CustomTkinter | Dark-themed, modern desktop dashboard |
| **Concurrency** | `concurrent.futures.ThreadPoolExecutor` | Parallel multi-file scanning for the manual scan mode |
| **Enforcement Mechanism** | Git hooks (`core.hooksPath`) | System-wide, per-user pre-commit interception |
| **Configuration** | `json` (standard library) | Single-source protection state, atomically written |

---

## 📂 Project Structure

```
GitGuard/
├── config.json              # Single source of truth: { "active": true/false }
├── config_manager.py         # Atomic, self-healing read/write for config.json
├── scanner.py                  # Core detection engine — Git hook path + manual scan path
├── gui.py                        # CustomTkinter dashboard: toggle + manual scanner
├── installer.py                    # Registers/unregisters the global Git hook
├── hooks/
│   └── pre-commit                    # Shell trigger invoked automatically by Git
├── run_gitguard.bat                    # One-click GUI launcher
├── install_gitguard.bat                  # One-click, one-time hook registration
├── requirements.txt
└── README.md
```

---

## 🚀 Getting Started

### Prerequisites

| Requirement | Notes |
|---|---|
| Windows 10 / 11 | Git hooks on Windows run through Git Bash's `sh`, which GitGuard's hook script targets directly |
| Python 3.11+ | [python.org](https://www.python.org/downloads/) — check "Add Python to PATH" during install |
| Git for Windows | [git-scm.com](https://git-scm.com/download/win) |

### Installation

```powershell
# 1. Place the project at F:\GitGuard (paths are configured for this location)

# 2. Create and activate a virtual environment
cd F:\GitGuard
python -m venv .venv
.\.venv\Scripts\Activate.ps1

# 3. Install the one GUI dependency
pip install -r requirements.txt

# 4. Register the global Git hook (one time only)
python installer.py
```

---

## 🖱️ Usage

**Everyday Git usage — no extra steps:**
```powershell
git add .
git commit -m "message"
```
If a staged file contains a high-confidence secret pattern, the commit is blocked with a red terminal warning showing the exact file and line number. A clean commit proceeds exactly as if GitGuard weren't installed.

**The dashboard:**
```powershell
python gui.py
```
- Flip the **Protection** toggle to instantly pause or resume enforcement — the change applies system-wide, immediately, with no restart.
- Click **Scan Local Directory** to audit any folder on the system — Git repository or not — with live, color-coded, multithreaded results.

**Pausing without the GUI:**
```powershell
python config_manager.py off
python config_manager.py on
python config_manager.py status
```

---

## 🔎 Security Design Decisions

Presented honestly, the way a real threat model should be:

| Decision | Reasoning |
|---|---|
| Corrupted `config.json` defaults to **protection ON** | A scanner that fails *open* on corruption is a silent security hole — corruption must never be interpreted as "safe to skip" |
| One unreadable file never aborts a scan | A single locked/permission-denied file must not become a way to block every future commit indefinitely |
| Diff-only scanning, not full-repository scanning | Keeps the hook fast enough that developers never feel incentivized to bypass it out of impatience |
| Precision-over-recall pattern design | A hook that cries wolf gets disabled by frustrated developers — every pattern requires a real structural signal |
| Global hook registration is a **default**, not a lock | `git config --global core.hooksPath` is honestly a per-user *default*. It does **not** prevent a per-repository `core.hooksPath` override, and it does **not** prevent `git commit --no-verify` — that flag is Git's own built-in bypass and no hook script can intercept it. This is stated plainly in the installer's own output, not hidden. |

---

## 🗺️ Roadmap & Known Limitations

Built to be honest about where it stands, not oversold:

| Area | Current State | Planned Improvement |
|---|---|---|
| Detection Method | High-confidence regex patterns only | Add entropy-based detection for secrets with no recognizable prefix/format |
| Bypass Resistance | Relies on Git's own hook mechanism | `--no-verify` and per-repo `hooksPath` overrides remain possible — this is a Git limitation, not a GitGuard one |
| Scan Scope (Git hook) | Staged files only, per commit | Optional full-repository historical scan for auditing pre-existing commits |
| Platform Support | Windows only (hook script targets Git Bash `sh`) | Cross-platform hook script for macOS/Linux |
| Cross-Machine Enforcement | Per-user-account, local machine only | Team-wide enforcement would require a server-side (pre-receive) hook layer as well |

---

## ⚠️ Disclaimer

GitGuard is a **local, client-side preventive control**, not a complete secrets-management program. It reduces the chance of a secret accidentally reaching Git history via ordinary developer workflow — it is not a substitute for proper secret storage (environment variables, a vault service, CI/CD secret injection), and it cannot enforce anything on a machine where the hook itself isn't installed or has been deliberately bypassed. Treat it as one layer in a defense-in-depth strategy, not the only layer.

---

## 📄 License

No license has been specified yet for this repository. Until one is added, all rights are reserved by the author. If you'd like others to be able to freely reuse this code, consider adding a permissive license such as [MIT](https://choosealicense.com/licenses/mit/) before making the repo public.

---

## 📬 Contact

<div align="center">

**Abdur Rahman Khan**
Computer Science Undergraduate — UET Peshawar

[![Gmail](https://img.shields.io/badge/Gmail-D14836?style=for-the-badge&logo=gmail&logoColor=white)](mailto:abdurrehman200khan@gmail.com)
[![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=for-the-badge&logo=linkedin&logoColor=white)](https://www.linkedin.com/in/abdur-rahman-khan-a51ba33ab/)
[![GitHub](https://img.shields.io/badge/GitHub-100000?style=for-the-badge&logo=github&logoColor=white)](https://github.com/AbdurRahmanKhan000)

If this project is useful to you, consider giving it a ⭐ — it helps others find it too.

</div>
