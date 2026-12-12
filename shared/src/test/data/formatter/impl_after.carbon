impl forall [T: type]
    T as I {
  fn F();
}
impl forall [T: type] C(T) as
    I {
}
impl forall [
  T: type,
  U: type
] C(T, U) as I {
}
class D {
  extend impl as
      I {
  }
}
impl forall [T: CppRange where .ValueType impls Copy]
    T as Iterate where
        .ElementType = T.ValueType and
        .CursorType = (T.Iterator, T.Sentinel) {
}
impl i32 as I where
        .T = i32 {
}
impl i32 as I
    where .T = i32 {
}
impl i32 as I
    where
        .T = i32 and
        .U = i32 {
}
