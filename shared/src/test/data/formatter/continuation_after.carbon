package Foo
    library "bar";
import Core
    library "range";
export
    X;
alias A =
    Very.Long.Name;
fn Decl(x: i32)
    -> i32;
fn Def(x: i32)
    -> i32 {
  return
      x;
}
fn Terse(x: i32) -> i32 =>
    x + 1;
class C[T: type]
    (x: T) {
  extend base:
      B;
}
class D {
  adapt
      i32;
}
interface I
    (T: type) {
  let U: type =
      i32;
  require Self impls
      J;
}
constraint N
    (T: type);
choice Ch
    (T: type) {
  A
}
fn Exprs(a: i32, b: i32, c: bool, d: bool) {
  var x: i32 = a +
      b +
      a * b;
  var y: i32 = a
      - b;
  x =
      a + b;
  x +=
      a;
  let e: bool = c and
      d and
      c;
  let f: bool = c
      or d;
  let g: i32 = p.q
      .r
      .s;
  let h: i32 = p->q
      ->r;
  let l: auto = fn (x: i32)
      -> i32 {
    return x;
  };
  let m: auto = fn =>
      1;
}
