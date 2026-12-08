let {.a = x: i32, .b = y: i32} = s;
let {a: i32, b: i32} = s;
let {.a = x: i32, _} = s;
let {.a = x: i32, _,} = s;
let {_: i32} = s;
var {.a = x: i32, b: i32} = s;
let {var a: i32, unused b: i32} = s;
let {.a = {.b = x: i32}, .c = (y: i32, z: i32)} = s;
let {} = s;
fn F({.a = x: i32, b: i32 = 1});
let {.a x: i32} = s;
let {.a, .b = y: i32} = s;
let {.1 = x: i32} = s;
let {_ .a = x: i32} = s;
let {_, .a = x: i32} = s;
let {{.b = x: i32}} = s;
let {(x: i32, y: i32)} = s;
let {_ = x} = s;
let {.a = x: i32
let Next: i32 = 1;
let {.a
let Next2: i32 = 1;
