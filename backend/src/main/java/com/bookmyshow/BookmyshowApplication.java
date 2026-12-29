package com.bookmyshow;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
@SpringBootApplication(exclude = MongoAutoConfiguration.class) // com.bookmyshow.mongo.Mongo connects instead
public class BookmyshowApplication {
    public static void main(String[] args) {
        SpringApplication.run(BookmyshowApplication.class, args);
    }
}
