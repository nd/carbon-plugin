""
"ok"
"\""
"\n"
"\\"
"\\\""
"\z"

"
"

// tab:
"	"

#""#
#"ok"#
#"  \#"  "#

##"Raw strings #"nesting"#"##
#"Tab is expressed as \t. Example: '\#t'"#


'''
'''

'''cpp
int main() {
}
'''

// unterminated char literal, invalid block string:
'
''


'''
escape: \'''
'''

#'''
  ''' <-- This is not the end of the string.
  '''#

// unterminated raw char literal, invalid raw block string:
#'
#''

// char literals:
'a'
'\''
'\n'
'ab'
'a
#'a'#
#'\#''#
