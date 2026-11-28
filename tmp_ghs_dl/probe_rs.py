from qrcode.base import rs_blocks
import qrcode.constants as C, inspect
print('SIG', inspect.signature(rs_blocks))
b = rs_blocks(1, C.ERROR_CORRECT_L)
print('TYPE', type(b), 'LEN', len(b))
print('B0', b[0], type(b[0]))
print('B1', b[1] if len(b) > 1 else None)
b5 = rs_blocks(5, C.ERROR_CORRECT_M)
print('V5M', b5)
