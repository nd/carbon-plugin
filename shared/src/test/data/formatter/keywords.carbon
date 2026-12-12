package  Foo  library  "bar";
import  Core;
class  C { var  x: i32; fn M[ self: Self](n: i32) -> Self* { return  &self; } }
fn F(a: i32) -> i32 { var v: array (bool, 10); let t: type=Self; return F(a  as  i32); }
fn G() { if(true) { return; }  else  if  (false) { return; }  else { while(false) { break; } } }
fn H() { for(x: i32  in  Core.Range(10)) { continue ; } return typeof (1); }
impl i32 as Iterate  where.CursorType = i32  and.ElementType = i32 { fn M[self: Self]() -> i32 { return self.x; } }
