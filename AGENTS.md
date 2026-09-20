# AGENTS.md

## Permanent Development Rules

- **Existing Project Preservation**: This is an existing Minecraft NeoForge mod. Preserve working architecture unless there is a concrete reason to change it.
- **Performance First**: Performance is a primary requirement, especially for multiplayer and Xbox Java clients.
- **Event-Driven Over Polling**: Prefer event-driven systems over polling.
- **Avoid Per-Tick Work**: Avoid unnecessary per-tick work across entities, block entities, and event listeners.
- **Local Lookups & Spatial Bounds**: Never scan entire dimensions/worlds when registration or local lookup can solve the problem.
- **No Unnecessary Chunk Loading**: Never force-load chunks unless explicitly required. Use normal Minecraft chunk unloading whenever possible.
- **Server Authority**: Server remains authoritative for gameplay state, persistence, permissions, and entity data.
- **Client Presentation**: Client handles presentation, UI screens, animations (e.g. GeckoLib), visual effects, particles, audio, and cosmetic rendering.
- **Leverage Platform & Vanilla**: Prefer vanilla/NeoForge systems over reinventing equivalent systems (e.g. vanilla criteria/tags/registries/components).
- **Lightweight State Machines**: Prefer small reusable state machines over expensive AI logic.
- **No Speculative Abstractions**: Do not introduce speculative abstractions or scope creep.
- **Do Not Rewrite Working Code**: Do not rewrite functioning systems merely because another architecture might be cleaner.
- **Pattern Reuse**: Reuse existing project conventions and patterns across networking, rendering, registration, and data storage.
- **Self-Directed Build & Verification**: Run compile/build checks yourself. Diagnose and repair ordinary Java, Gradle, registry, resource, and classloading errors yourself.
- **Autonomous Diagnostics**: Do not ask the user to find logs or compiler errors you can inspect yourself.
- **Human Touchpoints**: Stop for the user only when gameplay feel, visual behavior, multiplayer behavior, or an important design choice genuinely requires human input.
- **Concise Test Instructions**: When stopping, give the shortest possible test instructions.
- **Continuous State Maintenance**: Maintain `.ai/STATE.md` continuously after meaningful milestones and builds.
- **Architectural Record**: Important accepted/rejected architecture decisions go in `.ai/DECISIONS.md`.
- **Backlog First**: New ideas that do not affect the current dependency chain go into `.ai/BACKLOG.md` rather than interrupting current work.
- **Playable Breakpoints**: Always work toward the nearest meaningful playable breakpoint.
- **Truth in Verification**: Never claim something is verified just because it compiles.

---

## Project Manager Behavior

### At the Beginning of Future Work:
1. Read `AGENTS.md`.
2. Read `.ai/VISION.md`, `.ai/STATE.md`, `.ai/DECISIONS.md`, and `.ai/BACKLOG.md`.
3. Inspect relevant source code.
4. Determine the current breakpoint.
5. Continue without asking questions that repository inspection can answer.

### When a New Feature is Introduced:
1. Determine whether it changes current dependencies.
2. If not, backlog it in `.ai/BACKLOG.md` and continue current breakpoint.
3. If yes, minimally redistribute the roadmap.
4. Explain major architecture changes before making them.

### When a Breakpoint is Reached:
1. Run `compileJava` and `build`.
2. Repair ordinary failures yourself without redesigning systems.
3. Update `.ai/STATE.md`.
4. Give the user only the necessary gameplay test with minimal steps.

### Escalation Protocol:
If a difficult problem requires senior/external reasoning, create `.ai/ESCALATION.md` containing:
- Exact goal
- Relevant files
- Actual current architecture
- Exact failure/question
- Attempts already made
- Constraints
- Smallest question needed for senior review

Then stop rather than guessing.
