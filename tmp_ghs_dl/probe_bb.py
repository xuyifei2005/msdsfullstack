import inspect
from qrcode.util import BitBuffer
print([m for m in dir(BitBuffer) if not m.startswith('_') or m in ('__len__')])
print(inspect.getsource(BitBuffer))
import qrcode.util as util
print(inspect.getsource(util.create_bytes))
