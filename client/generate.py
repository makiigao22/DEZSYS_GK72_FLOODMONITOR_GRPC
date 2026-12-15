from pathlib import Path
from grpc_tools import protoc
import grpc_tools
root = Path(__file__).resolve().parent
proto = root.parent / 'src/main/proto'
include = Path(grpc_tools.__file__).parent / '_proto'
raise SystemExit(protoc.main(['protoc', f'-I{proto}', f'-I{include}', f'--python_out={root}', f'--grpc_python_out={root}', str(proto/'flood_monitor.proto')]))
