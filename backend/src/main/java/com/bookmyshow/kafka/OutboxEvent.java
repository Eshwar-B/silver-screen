package com.bookmyshow.kafka;

import com.bookmyshow.entity.baseEntity;
import jakarta.persistence.*;

/** An event waiting to be sent to Kafka. Saved together with the booking or payment it is about. */
@Entity
@Table(name = "outbox_events")
public class OutboxEvent extends baseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 100) private String topic;
    @Column(name = "event_key", nullable = false) private String key;
    /** Simple name of a class in com.bookmyshow.kafka.event. */
    @Column(name = "event_type", nullable = false, length = 100) private String type;
    @Column(nullable = false, columnDefinition = "TEXT") private String payload;

    protected OutboxEvent() {}

    OutboxEvent(String topic, String key, String type, String payload) {
        this.topic = topic;
        this.key = key;
        this.type = type;
        this.payload = payload;
    }

    public Long getId() { return id; }
    public String getTopic() { return topic; }
    public String getKey() { return key; }
    public String getType() { return type; }
    public String getPayload() { return payload; }
}
