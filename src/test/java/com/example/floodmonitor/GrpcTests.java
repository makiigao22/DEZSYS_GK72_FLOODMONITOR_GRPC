package com.example.floodmonitor;
import com.example.floodmonitor.grpc.*;
import com.example.floodmonitor.transport.*;
import com.example.floodmonitor.repository.StationRepository;
import com.example.floodmonitor.service.FloodService;
import io.grpc.*;
import io.grpc.inprocess.*;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.*;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
class GrpcTests {
 FloodService service; StationRepository repo; Server server; ManagedChannel channel; FloodMonitorServiceGrpc.FloodMonitorServiceBlockingStub stub;
 @BeforeEach void setup() throws Exception {repo=new StationRepository();service=new FloodService(repo);service.init();String name=InProcessServerBuilder.generateName();server=InProcessServerBuilder.forName(name).directExecutor().addService(new GrpcFloodService(service)).build().start();channel=InProcessChannelBuilder.forName(name).directExecutor().build();stub=FloodMonitorServiceGrpc.newBlockingStub(channel).withDeadlineAfter(10,TimeUnit.SECONDS);}
 @AfterEach void close(){channel.shutdownNow();server.shutdownNow();}
 ListMeasurementsRequest.Builder history(){return ListMeasurementsRequest.newBuilder().setStationId("ST-001");}
 @Test void stations(){assertEquals(4,stub.listStations(ListStationsRequest.getDefaultInstance()).getStationsCount());}
 @Test void station(){assertEquals("ST-001",stub.getStation(GetStationRequest.newBuilder().setStationId("ST-001").build()).getId());}
 @Test void missing(){assertEquals(Status.Code.NOT_FOUND,assertThrows(StatusRuntimeException.class,()->stub.getStation(GetStationRequest.newBuilder().setStationId("X").build())).getStatus().getCode());}
 @Test void latest(){assertEquals("ST-001",stub.getLatestMeasurement(GetLatestMeasurementRequest.newBuilder().setStationId("ST-001").build()).getStationId());}
 @Test void time(){var m=service.latest("ST-001");var t=ProtoMapper.timestamp(m.timestamp());assertEquals(1,stub.listMeasurements(history().setFrom(t).setTo(t).build()).getMeasurementsCount());}
 @Test void invalidTime(){assertEquals(Status.Code.INVALID_ARGUMENT,assertThrows(StatusRuntimeException.class,()->stub.listMeasurements(history().setFrom(ProtoMapper.timestamp(Instant.now())).setTo(ProtoMapper.timestamp(Instant.EPOCH)).build())).getStatus().getCode());}
 @Test void presence(){service.update("ST-001",Map.of("isActive",false));assertEquals(1,stub.listStations(ListStationsRequest.newBuilder().setIsActive(false).build()).getStationsCount());assertEquals(4,stub.listStations(ListStationsRequest.getDefaultInstance()).getStationsCount());}
 @Test void levels(){var s=service.station("ST-001");assertEquals(com.example.floodmonitor.model.WarningLevel.NORMAL,service.level(s,299));assertEquals(com.example.floodmonitor.model.WarningLevel.WARNING,service.level(s,300));assertEquals(com.example.floodmonitor.model.WarningLevel.CRITICAL,service.level(s,370));}
 @Test void limits(){for(int i=0;i<110;i++)service.tick();assertEquals(100,stub.listMeasurements(history().build()).getMeasurementsCount());for(int n:new int[]{0,1001})assertEquals(Status.Code.INVALID_ARGUMENT,assertThrows(StatusRuntimeException.class,()->stub.listMeasurements(history().setLimit(n).build())).getStatus().getCode());}
 @Test void empty(){assertEquals(0,stub.listMeasurements(history().setTo(ProtoMapper.timestamp(Instant.EPOCH)).build()).getMeasurementsCount());}
 @Test void mapping(){var m=service.latest("ST-001");var p=ProtoMapper.measurement(m);assertEquals(m.timestamp(),ProtoMapper.instant(p.getTimestamp()));assertEquals(m.warningLevel(),ProtoMapper.filter(p.getWarningLevel()));assertEquals("STATION_STATUS_"+m.status().name(),p.getStatus().name());}
 @Test void streamingAndCancellation() throws Exception {var q=new LinkedBlockingQueue<Measurement>();var ctx=Context.current().withCancellation();ctx.run(()->FloodMonitorServiceGrpc.newStub(channel).subscribeMeasurements(SubscribeMeasurementsRequest.newBuilder().setStationId("ST-001").setWarningLevel(WarningLevel.WARNING_LEVEL_NORMAL).build(),new StreamObserver<Measurement>(){public void onNext(Measurement m){q.add(m);}public void onError(Throwable t){}public void onCompleted(){}}));try{assertEquals(1,service.subscriberCount());assertTrue(q.isEmpty());service.tick();service.tick();for(int i=0;i<2;i++){var m=q.poll(2,TimeUnit.SECONDS);assertNotNull(m);assertEquals("ST-001",m.getStationId());assertEquals(WarningLevel.WARNING_LEVEL_NORMAL,m.getWarningLevel());}assertTrue(q.isEmpty());}finally{ctx.cancel(null);}for(int i=0;i<100 && service.subscriberCount()!=0;i++)Thread.sleep(10);assertEquals(0,service.subscriberCount());}
 @Test void deadline(){assertEquals(Status.Code.DEADLINE_EXCEEDED,assertThrows(StatusRuntimeException.class,()->stub.withDeadlineAfter(-1,TimeUnit.SECONDS).listStations(ListStationsRequest.getDefaultInstance())).getStatus().getCode());}
}
