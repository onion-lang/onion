---
name: audit
description: Find gaps in the contracts (requires, ensures, invariant) of an Onion file by letting an AI model of another maker attack them. Use when the user asks to audit or review a specification, or after you wrote contracts that must be right.
---

# Auditing Onion contracts

You wrote the specification, or a model like you did, so you are the wrong one to judge it.
`onion audit` hands it to another model, which must return an implementation that is plainly wrong and
that the compiler still proves.

1. **Ask the user first** which agent may see the specification, unless they have said so: it is sent to
   that agent's service. Offer one of another maker than yours: `codex` (OpenAI), `claude` (Anthropic), or `agy`
   with `--model`. `codex` and `claude` run without tools. `agy` keeps its tools and may read the user's files
   and use connected services: say so before you offer it.
2. **Run it**, naming yourself as the author:
   `onion audit --with codex --author claude src/cart.on`. It can take minutes for each round.
3. **Exit code 1, a hole:** show the user the wrong implementation and its `WRONG:` line in plain words, and
   ask whether it would be acceptable. If not, add the `ensures` that rules it out, prove the real body
   again, and audit again.
4. **Exit code 0:** report "this model found no hole", with the auditor's name. It is not a proof.
5. **Exit code 2:** nothing was audited. Say why.

- Do not audit with your own model and call it independent. If no other agent is installed, say so.
- Do not argue a hole away. The user decides whether it matters.
- Do not weaken a clause or add `@Loose` to end an audit.
