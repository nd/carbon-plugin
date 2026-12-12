fn Int32()
    -> type = "int.make_type_32";
fn Int64() -> type
    = "int.make_type_64";
fn IntN(n: i32) -> type =
    "int.make_type_signed";
impl forall [T: type]
    T as I;
extend impl as
    J;
impl i32 as I
    where .T = i32;
impl i32 as I where
        .T = i32 and
        .U = i32;
fn F() {
  var x: i32 =
      1;
  var y: i32
      = 2;
  let a: i32 =
      1;
  let b: i32
      = 2;
}
let c: i32 =
    3;
