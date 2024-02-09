# customer

Helidon MP application that uses JPA with an in-memory H2 database.

## Build and run


With JDK21
```bash
mvn package
java -jar target/customer.jar
```

## Exercise the application

1. Get all customers:
```
curl -X GET http://localhost:8080/customer/ | json_pp
  % Total    % Received % Xferd  Average Speed   Time    Time     Time  Current
                                 Dload  Upload   Total   Spent    Left  Speed
100   465    0   465    0     0  43843      0 --:--:-- --:--:-- --:--:-- 46500
[
   {
      "email" : "ironman@cloudbank.helidon",
      "id" : 1,
      "name" : "Iron Man"
   },
   {
      "email" : "hulk@cloudbank.helidon",
      "id" : 2,
      "name" : "Hulk"
   },
   {
      "email" : "thor@cloudbank.helidon",
      "id" : 3,
      "name" : "Thor Odinson"
   },
   {
      "email" : "captainamerica@cloudbank.helidon",
      "id" : 4,
      "name" : "Captain America"
   },
   {
      "email" : "blackwidow@cloudbank.helidon",
      "id" : 5,
      "name" : "Black Widow"
   },
   {
      "email" : "hawkeye@cloudbank.helidon",
      "id" : 6,
      "name" : "Hawkeye"
   },
   {
      "email" : "blackpanther@cloudbank.helidon",
      "id" : 7,
      "name" : "Black Panther"
   }
]
```


2. Get 1 customer:
```
curl -X GET http://localhost:8080/customer/1 | json_pp
  % Total    % Received % Xferd  Average Speed   Time    Time     Time  Current
                                 Dload  Upload   Total   Spent    Left  Speed
100    62    0    62    0     0   4644      0 --:--:-- --:--:-- --:--:--  4769
{
   "email" : "ironman@cloudbank.helidon",
   "id" : 1,
   "name" : "Iron Man"
}
```

3. Create a customer:

```
curl -X POST -H 'Content-Type: application/json' \
      -d '{ "name":"thanos","email":"thanos@cloudbank.helidon"}' \
      http://localhost:8080/customer

curl -X PUT -H "Content-Type: application/json" -d '{"email" : "thanos@cloudbank.helidon", name: "Thanos"}' http://localhost:8080/customer
```


## Try metrics

```
# Prometheus Format
curl -s -X GET http://localhost:8080/metrics
# TYPE base:gc_g1_young_generation_count gauge
. . .

# JSON Format
curl -H 'Accept: application/json' -X GET http://localhost:8080/metrics
{"base":...
. . .
```



## Try health

```
curl -s -X GET http://localhost:8080/health
{"outcome":"UP",...

```


## Building a Native Image

The generation of native binaries requires an installation of GraalVM 22.1.0+.

You can build a native binary using Maven as follows:

```
mvn -Pnative-image install -DskipTests
```

The generation of the executable binary may take a few minutes to complete depending on
your hardware and operating system. When completed, the executable file will be available
under the `target` directory and be named after the artifact ID you have chosen during the
project generation phase.



### Database Setup

Start your database before running this example.

Example docker commands to start databases in temporary containers:

H2:
```
docker run --rm --name h2 -p 9092:9082 -p 8082:8082 nemerosa/h2
```
For details, see https://www.h2database.com/html/cheatSheet.html



## Building the Docker Image

```
docker build -t customer .
```

## Running the Docker Image

```
docker run --rm -p 8080:8080 customer:latest
```

Exercise the application as described above.
                                

## Run the application in Kubernetes

If you don’t have access to a Kubernetes cluster, you can [install one](https://helidon.io/docs/latest/#/about/kubernetes) on your desktop.

### Verify connectivity to cluster

```
kubectl cluster-info                        # Verify which cluster
kubectl get pods                            # Verify connectivity to cluster
```

### Deploy the application to Kubernetes

```
kubectl create -f app.yaml                  # Deploy application
kubectl get pods                            # Wait for quickstart pod to be RUNNING
kubectl get service  customer         # Get service info
```

Note the PORTs. You can now exercise the application as you did before but use the second
port number (the NodePort) instead of 8080.

After you’re done, cleanup.

```
kubectl delete -f app.yaml
```
                                

## Building a Custom Runtime Image

Build the custom runtime image using the jlink image profile:

```
mvn package -Pjlink-image
```

This uses the helidon-maven-plugin to perform the custom image generation.
After the build completes it will report some statistics about the build including the reduction in image size.

The target/customer-jri directory is a self contained custom image of your application. It contains your application,
its runtime dependencies and the JDK modules it depends on. You can start your application using the provide start script:

```
./target/customer-jri/bin/start
```

Class Data Sharing (CDS) Archive
Also included in the custom image is a Class Data Sharing (CDS) archive that improves your application’s startup
performance and in-memory footprint. You can learn more about Class Data Sharing in the JDK documentation.

The CDS archive increases your image size to get these performance optimizations. It can be of significant size (tens of MB).
The size of the CDS archive is reported at the end of the build output.

If you’d rather have a smaller image size (with a slightly increased startup time) you can skip the creation of the CDS
archive by executing your build like this:

```
mvn package -Pjlink-image -Djlink.image.addClassDataSharingArchive=false
```

For more information on available configuration options see the helidon-maven-plugin documentation.
                                
