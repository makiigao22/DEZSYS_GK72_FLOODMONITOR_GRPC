package com.example.floodmonitor.grpc;
import com.example.floodmonitor.transport.*;
import io.grpc.*;
import java.util.concurrent.TimeUnit;
public class JavaClient {
 public static void main(String[] args) throws InterruptedException {
  var channel=ManagedChannelBuilder.forTarget(args.length>0?args[0]:"localhost:9090").usePlaintext().build();
  try {
   var stub=FloodMonitorServiceGrpc.newBlockingStub(channel);
   System.out.println(stub.withDeadlineAfter(5,TimeUnit.SECONDS).listStations(ListStationsRequest.getDefaultInstance()));
   var stream=stub.withDeadlineAfter(30,TimeUnit.SECONDS).subscribeMeasurements(SubscribeMeasurementsRequest.newBuilder().setStationId("ST-001").build());
   while(stream.hasNext())System.out.println(stream.next());
  } catch(StatusRuntimeException e){System.out.println(e.getStatus());} finally {channel.shutdownNow().awaitTermination(5,TimeUnit.SECONDS);}
 }
}
