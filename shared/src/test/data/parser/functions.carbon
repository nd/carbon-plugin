fn F();
fn G(x: i32, y: i32) -> i32;
fn H[T: type](x: T) -> T { return x; }
fn Nested() { if (true) { while (false) {} } }
fn M[self: Self]();
fn R() -> ref i32;
fn V() -> val i32;
fn Form() ->? i32;
fn Terse(x: i32) -> i32 => x + 1;
fn TerseNoSemi() => 1
fn Builtin() -> i32 = "int.make_type_32";
fn BuiltinNoName() = ;
fn BuiltinNoSemi() = "name"
fn Garbage() 123 456;
fn NoSemi()
fn Next();
fn ReturnMissing() -> ;
private fn Modified();
fn Lambda() -> i32 => fn => 1;
fn Unclosed() {
  var x: i32 = 1;
