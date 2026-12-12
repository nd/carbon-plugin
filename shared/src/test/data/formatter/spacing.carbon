fn F(a: i32 ,b: i32){ return a ; }
fn G(){ F(1,2) ; }
var t: (i32,i32) = (1 ,2);
var u: (i32 , ) = (1 , );
var v: (i32, i32,) = (1, 2 ,);
fn H(){ F(1, 2 , ) ; }
fn J[T: type , U: type , ](x: T){}

// --- member_access.carbon

fn MemberAccess() {
var a: auto  =  s . is_prime [ n ] ;
var b: auto= Core . Range ( 1000 ) ;
var c:  auto =Sieve . Make ( ) ;
var d :auto=m [ i ] [ j ] ;
}

