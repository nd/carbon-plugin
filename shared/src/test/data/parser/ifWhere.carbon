alias A = if c then a else b;
alias B = if c then a else if d then b else e;
alias C = if c then a else b + 1;
alias D = if if c then d else e then a else b;
alias E = 1 + if c then a else b;
alias F = if c a else b;
alias G = if c then a b;
alias H = if c then
alias I = 1;
fn Ret() -> if true then i32 else i32* { return 0; }
alias J = T where .A = i32;
alias K = T where .Self impls I and .A == .B and .C = bool;
alias L = T where i32 = .U;
alias M = T where .A;
alias N = T where .A = i32 and
alias O = 1;
alias P = (T where .A = i32) where .B = i32;
fn Default[T: type where .A = i32 = i32]();
where Z = D;
where Z = D
where ;
where Z D;
