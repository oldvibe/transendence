package ma.wcupatlas.modules.chat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.shared.entity.AuditableEntity;


@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "conversations")
public class Conversation extends AuditableEntity
{

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "text")
    private ConversationType type = ConversationType.GLOBAL;

    @Column(length = 120)
    private String title;
}
