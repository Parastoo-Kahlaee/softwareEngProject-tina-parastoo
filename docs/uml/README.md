# Phase 2 UML diagrams

Java baseline: `d1c804be5927ad1a218f16542020e465b72763a3` (PR #7 merge into `member-2`). All diagrams refer to the Java 17 CLI implementation, not a future networked shop. The class diagram is divided into three views; member signatures are selected or abbreviated for legibility. UUID links in the domain and object views are logical references, not object-valued Java fields.

| View | Export | Editable source |
| --- | --- | --- |
| Class - application services | [class-services.svg](class-services.svg) | `render-uml.mjs` |
| Class - domain model | [class-domain.svg](class-domain.svg) | `render-uml.mjs` |
| Class - supporting types | [class-support.svg](class-support.svg) | `render-uml.mjs` |
| Object | [object.svg](object.svg) | `render-uml.mjs` |
| Activity (Member 1, PR #6) | [payment-activity.svg](payment-activity.svg) | [payment-activity.puml](payment-activity.puml) |
| Component | [component.svg](component.svg) | `render-uml.mjs` |
| Deployment | [deployment.svg](deployment.svg) | `render-uml.mjs` |
| Sequence (bonus) | [payment-sequence.svg](payment-sequence.svg) | `render-uml.mjs` |

## Regenerate

Run `node docs/uml/render-uml.mjs` from the repository root with Node.js 18 or later. This standalone source contains the editable diagram shapes, labels, relationships and geometry and regenerates the seven Member 2 SVGs without dependencies. It does not modify Member 1's activity diagram. The activity source is PlantUML; generate it independently with `java -jar plantuml.jar -nometadata -tsvg docs/uml/payment-activity.puml`.

The object diagram is an illustrative reachable snapshot after a successful purchase of two units and an eligible review. `U1`, `O1`, `P1`, and `A1` are symbolic UUID aliases. The activity and sequence diagrams distinguish a rejected receipt (returns a failed payment) from a failed post-charge stock recheck (marks the attempt failed and propagates a validation exception). No real external payment service, database, or concurrent transaction is implied.
