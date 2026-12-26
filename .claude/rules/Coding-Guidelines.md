# Coding rules

Scope: Java, Kotlin, C#, JavaScript/TypeScript (ES2026). Formatting is out of scope (project tooling owns it).
Where code conflicts with these rules, follow the rules; do not copy a pattern because the repo has it.
§Conventions = hard rules. Everything else = strong default; deviate only deliberately, with a reason comment at the point of deviation.
Priority on conflict: correct > clear > testable > easy to change > short/clever/fast (fast only with evidence).
"Correct" includes unrequested cases: other tenants/variants, midnight and year boundaries, missing optional data.

## Clarity
- Name the rule, not its decoding: `if (contract.requiresGuardianConsent())`, not an inline compound condition.
- A function either orchestrates (calls named steps) or computes; never both.
- Guard clauses first, main flow last and flat: `throw` on error, `return` when nothing to do, `continue` to skip. >2 nesting levels after guards → extract a function.
- Exceptions by what the condition guards. Kotlin: `require`/`requireNotNull` → invalid argument; `check`/`checkNotNull` → invalid state or broken invariant; `error()` → same as check in expression position. Java: `IllegalArgumentException`/`IllegalStateException` (`Objects.requireNonNull`, Guava `checkArgument`/`checkState`). C#: `ArgumentException` (+`ThrowIf…` helpers)/`InvalidOperationException`. JS/TS: `TypeError`/`RangeError` vs named `Error` subclass; TS assertion functions.
- Expected business outcomes (expired offer, declined payment) → domain exception or result sum type, not require/check.
- Every error message: what went wrong + identifiers to find the case (entity ids, unrecognized value, tenant).
- Never force-unwrap (`!!`, `Optional.get()`, C# `!`/`.Value`, TS non-null `!`); check explicitly with a message.
- Identifiers get own types (Kotlin value class, Java record, C# `readonly record struct`, TS branded type); validate on creation.
- Closed sets → enum or closed hierarchy; each external/DB code appears once as a named, documented constant.
- Multi-outcome result → sum type (`sealed` Kotlin/Java, closed record hierarchy C#, discriminated union TS) with exhaustive matching; never nullable+exception+flag.
- Immutable values and read-only collections; mutable state must not leave the function.
- No boolean/`null` parameters that switch behavior → separate functions or an enum/variant type.
- Long call chains / nested lambdas (Kotlin scope functions, Java streams, LINQ, nested arrow functions) → name intermediate values.
- Separate logical steps inside a function with an empty line; many such blocks → extract functions.

## Comments
- Default: no comment. First try a better name, an extracted function, a more precise type.
- Comment only what code cannot say: constraint, reason, assumption, expectation, trap, mirrored external/legacy behavior.
- Every line must carry needed context. 1–3 lines usually; longer → design doc, link it.
- Never: restated code, history/investigation (→ commit/PR/ticket; reference the ticket), filler ("Here we…", "Note that…"), section banners (→ extract).
- Doc comments state the contract (what callers may rely on, what is refused, why); omit ones that repeat the name.
- Update or delete comments in the same commit as the code. No commented-out code. `TODO` always has a ticket id.
- Ported code: reference the original source in one line.

## Naming
- Name the responsibility, not mechanism or hierarchy position. Storage/transport (`Db`, `Redis`, `Rest`) only in boundary implementation names, not in the role interface.
- Domain words from the project glossary, one term per concept everywhere.
- Spell words out (`premiumCalculator`, not `premCalc`; `context`, not `ctx`). Allowed: universal tech (`id`, `url`, `dto`) and glossary domain abbreviations (`IBAN`, `VAT`).
- Specificity proportional to scope; names read correctly at the call site.
- Classes/properties nouns; functions verbs; side-effect-free getters may be nouns.
- Booleans: positive yes/no questions (`isSigned`, `requiresUnderwriting`); never negated (`isNotValid`).
- Collections plural; maps `valuesByKey`. Units/time zones in the name only if the type does not carry them; prefer typed (duration, instant, money).
- American English, except identifiers mirroring an external source of truth, user-facing output, comments quoting such names.
- American spelling everywhere: identifiers, comments, docs and log messages (`behavior`, `serialize`, `normalize`, `canceled`), matching platform APIs; mixed spellings break search.
- No Hungarian prefixes, no type in name (`contractList`), no caller in name (`ValidatorForControllerX`). Rename when meaning changes (IDE refactoring).
- Avoid → do instead:
  - `Base…`/`…Base`/`Abstract…` → named collaborators + interface (see Inheritance).
  - `Common…`/`Shared…`/`General…` → name what it does; three jobs = three classes.
  - `Generic…`/`Default…` → name the distinguishing property; single implementation → no prefix.
  - `…Helper`/`…Util(s)` → free functions or methods on the operated type; stateful → named single-job class. Often hides a domain concept (`DateHelper` → `BusinessCalendar`).
  - bare `…Manager`/`…Handler`/`…Processor`/`…Service` → the real verb (`…Validator`, `…Calculator`, `…Importer`, `…Resolver`, `…Repository`).
  - bare `…Data`/`…Info`/`…Object`/`…Item`/`…Entity` → domain noun; `Entity`/`Dto`/`Table` only as layer markers.
  - `…Impl` → name by what is specific (`CachedTariffRateSource`, `SftpPolicyExporter`); one implementation → question the interface, unless a proxy needs it (see Interfaces for AOP proxies).
  - `I…` prefix → only in C# (its convention); never in Java/Kotlin/TS.
  - `…2`/`New…`/`Old…`/`…V2`/`Temp…`/`My…` → name the difference; delete the old one when the transition ends.
  - `Misc…`/`Other…`/`Stuff…` → find the concept, or move each member where it belongs.
  - Same for packages/namespaces: no `common`/`util`/`helper` packages; name by what the classes do.
- OK exceptions: domain terms (base premium/base rate → `BaseRateTable`), framework extension points (`Abstract…` of a framework), framework roles (`…Configuration`, `…Properties`, `…Controller`, `…ExceptionHandler`).

## Interfaces for AOP proxies
1. Prefer proxying the class: Spring Boot proxies classes (CGLIB) by default; Kotlin needs the `kotlin-spring` (all-open) plugin; AspectJ weaving and TS decorators need no interface.
2. If the platform needs an interface (typical .NET: non-virtual methods, `DispatchProxy`/Castle), the interface is justified; name it by role.
3. Name the implementation by what is specific (`DbContractRepository`, `LifePremiumCalculator`).
4. `…Impl` only if nothing distinguishes the single implementation; only the DI container references it.
5. Interface = module API; implementation at narrowest visibility the container accepts: Kotlin `internal`, Java package-private (+ unexported JPMS package), C# `internal sealed` registered in the same assembly, TS not exported from the entry point. Tests in the same module still see it (Kotlin test source sets, Java same-package tests, C# `InternalsVisibleTo`).
- Self-invocation (`this.method()`) bypasses every proxy (interface or subclass): the aspect silently does not run (no transaction/cache/security). Only AspectJ weaving intercepts it. Put aspect-bearing methods on a separate collaborator and call through it.

## SOLID
- SRP: one reason to change (one owner: business unit, schema owner, document layout, external API, regulator). Smells: "And" or vague word in name, >~5 constructor dependencies, large unrelated test fixtures, one variant's change touching shared paths.
- OCP: new product/tenant/external code = new class, not a new branch. Use: registry of implementations keyed by id (DI provides list; fail fast on duplicate key; explicit configured policy for unknown key); pipeline of small named steps behind one narrow interface; conditional component registration (profile/property) instead of `if (tenant == X)`. Do not pre-build extension points; two-branch `switch` is fine; abstract at the third case.
- LSP: no checking/casting supertype parameters (`require(insurance is LifeInsurance)` in an override of an `Insurance` method) → generic supertype or split interface; no "not supported" overrides or dummy returns; no stronger preconditions or weaker postconditions.
- ISP: interfaces shaped by consumer role (`ContractReader`/`ContractWriter`); single-method interface or function type is fine.
- DIP: interface at boundaries only (DB, other services, brokers, HTTP APIs, files/resources, clock, randomness, id generation). Business logic between boundaries: concrete class via constructor, unless an aspect proxy needs an interface. Never read system clock directly, generate random ids in domain logic, use static/global mutable state, or service-locator lookups. Static members/singletons: stateless pure functions and constants only.

## Inheritance
- Composition over inheritance. Classes closed by default (Kotlin default, Java `final`, C# `sealed`; TS: prefer interfaces/types/factories over class hierarchies). Opening a class needs a stated reason.
- "Can do X" → interface; "one of a fixed set" → closed hierarchy/sum type.
- Inherit implementation only if all hold: genuine domain is-a; superclass designed for extension (documented hooks, no "do not override" methods); no behavior a subclass may want to skip.
- Base-class smells: subclasses "opt in" by calling protected helpers (→ injected collaborator); stacked abstract classes differing only by position (→ name each added behavior as wrapper/strategy); abstract class holding only a protected field; base casting interface parameters; helper that is a domain concept.
- Refactor: list what the base provides → group by responsibility, name each group without "base" → inject → remainder is an interface (often nothing remains) → surviving template method: name after the algorithm, abstract hooks only, prefer a constructor-passed strategy. One responsibility per change.
- Replacements: inject collaborator; pass strategy/data at construction instead of overriding hooks; decorate by delegation (Kotlin `by`; elsewhere hand-written forwarding); free functions next to the type (Kotlin top-level/extension, TS exported functions, C# extension methods, Java static methods on a concept-named class like `PremiumRounding`, never `…Utils`).
- Tests: fixtures/builders/helper functions over abstract test classes; shared test superclasses only for framework wiring, without assertions or business setup.

## Tests
- Hard to test = design problem; fix the design.
- Decisions in pure functions (values in, values out); I/O (DB, messaging, HTTP, rendering, clock) at injected edges.
- Inject time, randomness, ids, environment; make collection ordering explicit; controllable clock in tests.
- Cheapest test that catches the bug: unit (no framework context; most rules) → integration (context/slice: wiring, persistence, serialization, config) → feature/e2e (business scenarios via public API).
- Doubles: DB = real containerized DB seeded by the test, never mocked (incl. query API); cache/broker = real container; generated files = compare to committed reference with documented regeneration; external HTTP = stub server or fake at boundary interface, not a mocked client; own collaborators = real when cheap and deterministic.
- Test the public API's promises, not implementation; private logic worth testing → extract and test it. Assert outcomes; verify interactions only when the effect is the point. One behavior per test; visible Arrange–Act–Assert; no logic in assertions.
- Test name = behavior sentence (Kotlin backticks, JUnit `@DisplayName`, xUnit `DisplayName`, JS description strings); not `test1`, not `Method_Scenario_Result` (names the implementation, goes stale on rename) — in every language, C# included. Flat structure: no nested test classes/groups; split large classes by behavior.
- Code without a variant gate (tenant, product, region, flag) runs for all variants; a ticket naming one variant does not narrow it. Decide reach deliberately and test each reached variant.

## Maintainability
- Duplication beats the wrong abstraction; extract only when call sites need the same thing for the same reason; abstraction growing per-caller flags → inline and restart.
- Package by feature (`premium`, `claims`, `documents`), then by layer if needed.
- Variation: tenants → conditional registration; products → implementation per product behind interface + registry; data-driven codes → explicit registry/resolver with fail-fast or configured fallback; never reflection on class names from data.
- Improve names/extract functions within the ticket's scope; larger refactors in separate commits/PRs.
- Delete dead code, unused parameters, commented-out code, constant flags.

## Conventions (hard rules)
- Constructor injection only: no field/property/setter injection (Spring: no `@Autowired` on fields/properties, incl. `required = false`, incl. abstract bases; .NET: no property injection; Angular/NestJS: constructor parameters). Optional deps: nullable param, lazy provider (`ObjectProvider<T>`, `Lazy<T>`) or collection.
- Money, rates, percentages, coefficients: decimal type (`BigDecimal`, C# `decimal`, decimal library in JS/TS); never `double`/`float`/`number`. Externally forced floats (unowned DB column, stored procedure, `Math.pow`) → convert at the boundary; persistence mapping keeps the column type and exposes decimal. Always explicit scale and rounding mode. Floats fine for non-monetary counts.
- Time: inject a clock (`Clock`, .NET `TimeProvider`, TS clock interface); never read system time directly. Attaching a zone to a zone-less DB timestamp → use the producing zone (the clock's), never normalize to UTC (UTC offset + `.toLocalDate()` shifts dates across midnight). Distinct types for date/instant/duration (`LocalDate`/`Instant`/`Duration`/`Period`; `DateOnly`/`DateTimeOffset`/`TimeSpan`; `Temporal.PlainDate`/`Temporal.Instant`/`Temporal.Duration`, not `Date`); never raw millis/days.
- Doc comments: code-like values as code, symbol links in tool syntax (KDoc backticks + `[Symbol]`; Javadoc `{@code}`/`{@link}` or Markdown `///`; C# `<c>`/`<see cref>`; TSDoc backticks + `{@link}`). State contracts and reasons, not the signature.
- Kotlin: provide context parameters with `context(value) { }`, not `with(value) { }`; prefer value classes, `sealed` types, data classes; no hand-written `open` (kotlin-spring-opened classes are fine); no `!!` (use `requireNotNull`/`checkNotNull` with message or `?: error("…")`); document data-class/primary-constructor properties with `@param` in the class KDoc, not per-property KDoc.

## Final self-review
Before reporting a change as done, check every changed line against this list; fix violations, do not just report them.
- Precedent: nothing copied from existing code that breaks these rules; no unrelated refactoring mixed into the change.
- Names: no new `Base`/`Abstract`/`Common`/`Generic`/`Helper`/`Util`/`Manager`/`Impl` (except a proxy `…Impl` with nothing to distinguish it); no abbreviations beyond the allowed ones; glossary terms; American spelling.
- Flow: guards first, main flow ≤2 nesting levels; no boolean/`null` parameters that switch behavior.
- Failures: `require` for arguments, `check`/`error` for state (or the language's pair); every message carries ids; no force-unwrap; expected business outcomes are domain exceptions or result types.
- Comments: each new comment is warranted, about why, ≤3 lines; no restated code, history, filler or banners; no commented-out code; every `TODO` has a ticket.
- Types: identifiers and codes typed; money/rates decimal with explicit rounding; time from an injected clock; zones kept, not normalized to UTC.
- Design: reuse by composition, not a new superclass; new classes closed; new variant = new implementation, not a new branch; no extension points nobody asked for.
- DI/AOP: constructor injection only; no aspect method called on `this`; proxy implementations at narrowest visibility.
- Tests: new behavior covered through the public API; real containerized DB, never mocked; behavior-sentence names; flat structure; deterministic (injected clock/randomness); every variant the change reaches is tested.
