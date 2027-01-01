package ma.wcupatlas.modules.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatMessageRequest( @NotBlank(message = "Enter a message before sending.") @Size(max = 2000, message = "Keep the message at 2000 characters or fewer.") String content) 
{
}
