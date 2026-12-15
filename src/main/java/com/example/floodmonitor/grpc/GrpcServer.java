package com.example.floodmonitor.grpc;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import java.net.InetSocketAddress;
import java.io.IOException;
@Configuration
public class GrpcServer {
 @Bean(name = "grpcNetworkServer", destroyMethod = "shutdownNow") Server grpcServer(GrpcFloodService service,@Value("${grpc.host:localhost}") String host,@Value("${grpc.port:9090}") int port) throws IOException {
  return NettyServerBuilder.forAddress(new InetSocketAddress(host,port)).addService(service).build().start();
 }
}
