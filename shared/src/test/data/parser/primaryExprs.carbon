alias A1 = array(i32, 5);
alias A2 = array(array(i32, 2), N + 1)*;
alias A3 = array(i32 5);
alias A4 = array i32;
alias A5 = array(i32, 5;
alias T1 = typeof(x);
alias T2 = typeof(x.y)*;
alias T3 = typeof x;
alias T4 = typeof(x y);
alias F1 = form(ref i32);
alias F2 = form(var T*);
alias F3 = form(val C);
alias F4 = form(i32);
alias F5 = form i32;
alias L1 = fn => 1;
alias L2 = fn (x: i32) => x + 1;
alias L3 = fn [T: type](x: T) -> T { return x; };
alias L4 = fn [T: type] => T;
alias L5 = fn () -> i32 { return 1; }(());
alias L6 = fn () -> ref i32 => r;
alias L7 = fn () ->? i32 => r;
alias L8 = (fn);
alias L9 = fn () -> i32;
alias L10 = fn (x: i32)
fn Next();
fn F() {
  Call(fn (x: i32) { return x; });
  ;
  = 1;
}
alias Unclosed = fn () {
