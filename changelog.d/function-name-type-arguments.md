### Fixed

- **A function's name settles type arguments:** `new Machine(State::DRAFT, step)` and `kept(size)` compile.
  Before: E0066 or E0005, and you wrote the types or a lambda.
- **A private member of a generic class gets the right hint.** It said that the class is not Onion source; now it says to
  move the member under `public:`.
