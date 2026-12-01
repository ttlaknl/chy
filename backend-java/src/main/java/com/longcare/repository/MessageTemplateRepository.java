package com.longcare.repository;
import com.longcare.domain.MessageTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MessageTemplateRepository extends JpaRepository<MessageTemplate, String> {
}
