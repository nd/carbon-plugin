let a: i32 = 1;
let b: i32;
var c: i32 = 2;
var d: i32;
let (e: i32, f: i32) = (1, 2);
let (g: i32,) = (1,);
let (h: i32) = 1;
let () = ();
let (i: i32, var j: i32) = (1, 2);
var (k: i32, l: i32);
let _: i32 = 1;
let unused m: i32 = 1;
let ref n: i32 = a;
let runtime o: i32 = 1;
let template P: type = i32;
let generic Q: type = i32;
var ref r: i32;
var var s: i32;
let t:? i32 = 1;
let 1 = 1;
let {.a = x: i32} = {.a = 1};
class C[T: type](x: T, y: i32 = 0, z: i32 = _) {
  var v: i32;
  let w: i32 = 1;
}
class D[generic T: type, runtime U: type](self: Self, ref self) {}
class E[unused ref T: type](ref unused x: i32) {}
interface I {
  let N: type;
  let M: i32 = 0;
  let template K: type;
  let fn: type;
  let L;
}
let fn: i32 = 1;
let x i32 = 1;
let x: i32 = 1 2;
let (x: i32 y: i32) = 1;
let ;
let
let y: i32 = 1;
var z:
var z: i32;
let (x: i32,
  y: i32) = (1, 2);
let (x: i32,
let y: i32 = 1;
