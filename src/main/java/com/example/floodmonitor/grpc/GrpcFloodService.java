package com.example.floodmonitor.grpc;
import com.example.floodmonitor.transport.*;
import com.example.floodmonitor.service.FloodService;
import io.grpc.Status;
import io.grpc.stub.*;
import java.util.ArrayDeque;
import java.util.function.*;
import org.springframework.stereotype.Component;
@Component
public class GrpcFloodService extends FloodMonitorServiceGrpc.FloodMonitorServiceImplBase {
 private final FloodService service;
 public GrpcFloodService(FloodService service){this.service=service;}
 private String id(String id){if(id.isBlank())throw new IllegalArgumentException("stationId required");return id;}
 private <T> void unary(StreamObserver<T> o,Supplier<T> f){ T value; try{value=f.get();}catch(Exception e){o.onError(GrpcErrors.map(e));return;} o.onNext(value);o.onCompleted(); }
 @Override public void listStations(ListStationsRequest r,StreamObserver<ListStationsResponse> o){unary(o,()->ListStationsResponse.newBuilder().addAllStations(service.stations(r.hasRiver()?r.getRiver():null,r.hasIsActive()?r.getIsActive():null,r.hasWarningLevel()?ProtoMapper.filter(r.getWarningLevel()):null).stream().map(ProtoMapper::station).toList()).build());}
 @Override public void getStation(GetStationRequest r,StreamObserver<Station> o){unary(o,()->ProtoMapper.station(service.station(id(r.getStationId()))));}
 @Override public void getLatestMeasurement(GetLatestMeasurementRequest r,StreamObserver<Measurement> o){unary(o,()->{var m=service.latest(id(r.getStationId()));return ProtoMapper.measurement(m,service.effective(m));});}
 @Override public void listMeasurements(ListMeasurementsRequest r,StreamObserver<ListMeasurementsResponse> o){unary(o,()->ListMeasurementsResponse.newBuilder().addAllMeasurements(service.history(id(r.getStationId()),r.hasFrom()?ProtoMapper.instant(r.getFrom()):null,r.hasTo()?ProtoMapper.instant(r.getTo()):null,r.hasLimit()?r.getLimit():null,r.hasWarningLevel()?ProtoMapper.filter(r.getWarningLevel()):null).stream().map(ProtoMapper::measurement).toList()).build());}
 @Override public void listAlerts(ListAlertsRequest r,StreamObserver<ListAlertsResponse> o){unary(o,()->ListAlertsResponse.newBuilder().addAllAlerts(service.currentAlerts(r.hasRiver()?r.getRiver():null,r.hasWarningLevel()?ProtoMapper.filter(r.getWarningLevel()):null).stream().map(m->ProtoMapper.measurement(m,service.effective(m))).toList()).build());}
 @Override public void subscribeMeasurements(SubscribeMeasurementsRequest r,StreamObserver<Measurement> observer){
  try {service.station(id(r.getStationId()));var filter=r.hasWarningLevel()?ProtoMapper.filter(r.getWarningLevel()):null;
   var out=(ServerCallStreamObserver<Measurement>)observer;
   class Subscription implements Consumer<com.example.floodmonitor.model.Measurement> {
    final ArrayDeque<Measurement> queue=new ArrayDeque<>(); boolean closed;
    synchronized void start(){out.setOnCancelHandler(this::close);out.setOnReadyHandler(this::drain);if(!out.isCancelled())service.subscribe(this);else close();}
    synchronized void close(){closed=true;queue.clear();service.unsubscribe(this);}
    synchronized void drain(){if(closed)return;if(out.isCancelled()){close();return;}while(!queue.isEmpty()&&out.isReady()&&!out.isCancelled())out.onNext(queue.remove());}
    public synchronized void accept(com.example.floodmonitor.model.Measurement m){if(closed)return;if(out.isCancelled()){close();return;}if(!m.stationId().equals(r.getStationId())||(filter!=null&&m.warningLevel()!=filter))return;if(queue.size()>=32){close();out.onError(Status.RESOURCE_EXHAUSTED.withDescription("Slow subscriber").asRuntimeException());return;}queue.add(ProtoMapper.measurement(m));drain();}
   }
   new Subscription().start();
  }catch(Exception e){observer.onError(GrpcErrors.map(e));}
 }
}
