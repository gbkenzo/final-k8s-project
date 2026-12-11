package com.example.finalproject;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@SpringBootApplication
@RestController
public class FinalApplication {
    private final JdbcTemplate jdbc;

    public FinalApplication(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static void main(String[] args) {
        SpringApplication.run(FinalApplication.class, args);
    }

    @GetMapping("/")
    public String hello() {
        return "Hello World from Spring Boot!";
    }

    @GetMapping("/api/messages")
    public List<Message> getMessages() {
        return jdbc.query("SELECT id, content FROM messages ORDER BY id",
                (rs, row) -> new Message(rs.getLong("id"), rs.getString("content")));
    }

    @PostMapping("/api/messages")
    public ResponseEntity<Message> addMessage(@RequestBody Map<String, String> body) {
        String content = body.get("content");
        SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbc)
                .withTableName("messages").usingColumns("content")
                .usingGeneratedKeyColumns("id");
        long id = insert.executeAndReturnKey(Map.of("content", content)).longValue();
        return ResponseEntity.status(201).body(new Message(id, content));
    }

    @PutMapping("/api/messages/{id}")
    public ResponseEntity<Message> updateMessage(@PathVariable long id,
            @RequestBody Map<String, String> body) {
        String content = body.get("content");
        int rows = jdbc.update("UPDATE messages SET content = ? WHERE id = ?", content, id);
        if (rows == 0) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new Message(id, content));
    }

    @DeleteMapping("/api/messages/{id}")
    public ResponseEntity<Void> deleteMessage(@PathVariable long id) {
        int rows = jdbc.update("DELETE FROM messages WHERE id = ?", id);
        if (rows == 0) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    public record Message(long id, String content) { }
}
