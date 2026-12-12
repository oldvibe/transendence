# UML Diagrams

PlantUML sources — render with the VS Code PlantUML extension (or `plantuml.jar`).
Sources are the truth; regenerate PNGs, don't hand-edit them.

## Rendering (VS Code)

1. Install Java (`java -version` must work).
2. Install the **PlantUML** extension (jebbs.plantuml).
3. Download the jar once into the repo root:

```bash
curl -sL -o plantuml-1.2025.10.jar \
  https://github.com/plantuml/plantuml/releases/download/v1.2025.10/plantuml-1.2025.10.jar
```

4. In VS Code settings set `"plantuml.jar": "plantuml-1.2025.10.jar"`, then
   `Alt+D` previews any `.puml` file.
5. No Graphviz? Set `"plantuml.render": "local"` and add
   `!pragma layout smetana` at the top of a diagram (or render on the CLI with
   `-Playout=smetana`) — the bundled smetana engine replaces `dot`. Sequence
   diagrams do not use Graphviz, so `sequence-diagram.puml` works without that
   pragma.

The exported PNGs in this directory are ready to view or share, so teammates
do not need to install PlantUML just to read the diagrams.

## Render all PNGs from the CLI

```bash
java -jar plantuml-1.2025.10.jar -Playout=smetana -tpng docs/uml/*.puml
```

Commit both the `.puml` source and the generated `.png` when a diagram changes.

| File | Shows |
|---|---|
| [`class-diagram.puml`](class-diagram.puml) | MVP domain model: user/roles, cities/matches, catalog entities, (planned) trips/reviews, `AuditableEntity` |
| [`use-case-diagram.puml`](use-case-diagram.puml) | Actor goals: Visitor (public browse), Fan (trips/reviews/community/chat), Admin (moderation) |
| [`sequence-diagram.puml`](sequence-diagram.puml) | Vertical slice at API level: register → login → guard/interceptor → cities → detail → matches, plus error + token-refresh paths |
| [`deployment-diagram.puml`](deployment-diagram.puml) | Local dev topology now; docker-compose single-server target |

Domain notes behind the diagrams: [`../database.md`](../database.md) ·
Module boundaries: [`../architecture.md`](../architecture.md)
