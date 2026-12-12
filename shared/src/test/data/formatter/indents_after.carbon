class C {
  var x: i32;
  fn F[self: Self]() -> i32 {
    return self.x;
  }
}
interface I {
  fn G();
}
constraint N {
}
impl i32 as I {
  fn G() {
  }
}
choice Ch {
  A,
  B(i32)
}
match_first {
  impl i32 as I {}
}
fn H(n: i32) {
  if (n < 0) {
    return;
  } else {
    while (true) {
      break;
    }
  }
  for (x: i32 in Core.Range(10)) {
    continue;
  }
  match (n) {
    case 1 => {
      return;
    }
    default => {
      return;
    }
  }
  var s: {
    .a: i32,
    .b: i32
  } = {
    .a = 1,
    .b = 2
  };
  var f: auto = fn (x: i32) -> i32 {
    return x;
  };
}
