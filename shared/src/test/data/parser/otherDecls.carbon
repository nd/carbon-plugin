class C {
  adapt i32;
  base: B;
  extend base: B;
  extend base B;
  base B;
  friend F;
  friend fn;
  friend;
}
interface I {
  require impls J;
  require T impls J;
  require T J;
}
observe A == B;
observe A impls B;
observe A == B impls C == D;
observe A B;
choice Ordering { Less, Equal, Greater }
choice Opt(T: type) { None, Some(value: T), }
choice Bad { 1, fn, A }
choice NoBody;
match_first { impl i32 as I; impl f64 as I; }
match_first;
inline Cpp '''int x;''';
inline Cpp "int y;";
inline foo;
inline Cpp;
choice Unclosed {
  A,
