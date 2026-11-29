
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY . .

RUN mvn clean package -DskipTests

FROM tomcat:10.1-jdk17-temurin

# Change Tomcat HTTP port from 8080 to 10000
RUN sed -i 's/port="8080"/port="10000"/' /usr/local/tomcat/conf/server.xml

# Print the HTTP connector configuration in build logs
RUN grep 'Connector port=' /usr/local/tomcat/conf/server.xml

COPY --from=build /app/target/CollegeLostFound.war /usr/local/tomcat/webapps/ROOT.war

EXPOSE 10000

CMD ["catalina.sh", "run"]
