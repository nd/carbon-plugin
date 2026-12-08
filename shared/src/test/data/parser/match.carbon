fn Valid(x: i32) -> i32 {
  match (x) {
    case 0 => { return 0; }
    case y: i32 if (y > 10) => { return y; }
    case (a: i32, b: i32) => {}
    case {.a = c: i32} => { return c; }
    default => { return -1; }
  }
}
fn Errors(x: i32) {
  match x { default => {} }
  match (x) default => {}
  match (x) {}
  match (x) { let y: i32 = 1; case 1 => {} }
  match (x) { default => {} case 1 => {} }
  match (x) { default => {} default => {} }
  match (x) { case 1 {} }
  match (x) { case 1 => return; }
  match (x) { default {} }
  match (x) { case 1 if y => {} }
  match (x) { case 1 if (y => {} }
  match (x) { case => {} }
}
fn Typing(x: i32) {
  match (x) {
    case 1 =>
  }
  match (x) {
    case
