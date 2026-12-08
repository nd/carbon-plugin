fn Exprs() {
  F(1);
  x = 1;
  x += 2;
  ++x;
  F()
  G();
  ) ;
}
fn Keywords() {
  return;
  return x + 1;
  return var;
  break;
  continue;
  break
  continue;
  returned var r: i32 = 0;
  returned r;
}
fn Ifs() {
  if (a) { F(); }
  if (a) {} else {}
  if (a) {} else if (b) {} else {}
  if a {}
  if {}
  if (a) F();
  if (a b) {}
}
fn Loops() {
  while (a) { break; }
  for (x: i32 in r) { continue; }
  for (x: i32 : r) {}
  for (x: i32 r) {}
  for x in r {}
}
fn Decls() {
  let a: i32 = 1;
  var b: i32;
  private var c: i32;
  class C {}
  fn Inner() {}
  alias D = C;
  ... F(x);
  match (x) { case 1 => {} }
}
fn Unclosed() {
  if (a) {
    F();
