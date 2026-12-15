import argparse, asyncio, grpc
import flood_monitor_pb2 as p
import flood_monitor_pb2_grpc as g
from google.protobuf.timestamp_pb2 import Timestamp

def show(m):
    print(f'{m.station_id} | {m.timestamp.ToJsonString()} | {m.water_level} cm | {m.flow_rate} m³/s | rain {m.rainfall} mm/h | {m.temperature} °C | battery {m.battery_level}% | {p.StationStatus.Name(m.status)} | {p.WarningLevel.Name(m.warning_level)}')

def request(cls, a, fields):
    r=cls()
    for field in fields:
        value=getattr(a,field,None)
        if value is None: continue
        if field in ('from','to'):
            t=Timestamp(); t.FromJsonString(value); getattr(r,field).CopyFrom(t)
        elif field=='warning_level': setattr(r,field,p.WarningLevel.Value('WARNING_LEVEL_'+value))
        else: setattr(r,field,value)
    return r

async def stream(a):
    async with grpc.aio.insecure_channel(a.address) as channel:
        call=g.FloodMonitorServiceStub(channel).SubscribeMeasurements(request(p.SubscribeMeasurementsRequest,a,['station_id','warning_level']),timeout=a.stream_timeout)
        try:
            async for m in call: show(m)
        finally: call.cancel()

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('command',choices=['stations','station','latest','history','alerts','subscribe'])
    parser.add_argument('--address',default='localhost:9090'); parser.add_argument('--station-id'); parser.add_argument('--river'); parser.add_argument('--is-active',action=argparse.BooleanOptionalAction,default=None); parser.add_argument('--warning-level',choices=['NORMAL','WARNING','CRITICAL','UNKNOWN']); parser.add_argument('--from'); parser.add_argument('--to'); parser.add_argument('--limit',type=int); parser.add_argument('--timeout',type=float,default=5); parser.add_argument('--stream-timeout',type=float,default=60)
    a=parser.parse_args()
    try:
        if a.command=='subscribe': asyncio.run(stream(a)); return
        with grpc.insecure_channel(a.address) as channel:
            stub=g.FloodMonitorServiceStub(channel)
            if a.command=='stations': print(stub.ListStations(request(p.ListStationsRequest,a,['river','is_active','warning_level']),timeout=a.timeout))
            elif a.command=='station': print(stub.GetStation(request(p.GetStationRequest,a,['station_id']),timeout=a.timeout))
            elif a.command=='latest': show(stub.GetLatestMeasurement(request(p.GetLatestMeasurementRequest,a,['station_id']),timeout=a.timeout))
            elif a.command=='history':
                for m in stub.ListMeasurements(request(p.ListMeasurementsRequest,a,['station_id','from','to','limit','warning_level']),timeout=a.timeout).measurements: show(m)
            elif a.command=='alerts':
                for m in stub.ListAlerts(request(p.ListAlertsRequest,a,['river','warning_level']),timeout=a.timeout).alerts: show(m)
    except grpc.RpcError as e: print(f'{e.code().name}: {e.details()}')
    except KeyboardInterrupt: print('Abonnement beendet.')
    except ValueError as e: print(f'Ungültige Eingabe: {e}')
if __name__=='__main__': main()
