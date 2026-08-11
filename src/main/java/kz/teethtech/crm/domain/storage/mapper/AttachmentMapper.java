package kz.teethtech.crm.domain.storage.mapper;

import kz.teethtech.crm.domain.storage.dto.AttachmentResponse;
import kz.teethtech.crm.domain.storage.entity.Attachment;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface AttachmentMapper {

    AttachmentResponse toResponse(Attachment attachment);

    List<AttachmentResponse> toResponseList(List<Attachment> attachments);
}