### Fixed

- **A case of a `match` statement may end in any `if`:** `case "add" => { if n > 0 { xs << n } else { println("no") } }`
  was E0000, because the branches give different things. Nothing takes the value, so it does not matter.
- **`case WEEKLY if n > 1 =>` matches an enum constant.** Before, the guard made it E0002, and `Freq::WEEKLY` was needed.
- **A range of dates is an `Interval[LocalDate]`,** so a method that takes one accepts `from..to`.
