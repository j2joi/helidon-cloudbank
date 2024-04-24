package helidon.cloudbank.account.mapper;

import helidon.cloudbank.dto.JournalDto;
import helidon.cloudbank.account.model.Journal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface JournalMapper {

    JournalMapper INSTANCE = Mappers.getMapper(JournalMapper.class);

    @Mapping(source = "accountId", target = "accountId")
    @Mapping(source = "journalAmount", target = "journalAmount")
    @Mapping(source = "journalId", target = "journalId")
    @Mapping(source = "journalType", target = "journalType")
    @Mapping(source = "lraId", target = "lraId")
    @Mapping(source = "lraState", target = "lraState")
    JournalDto journalToJournalDto (Journal journal);

    @Mapping(source = "accountId", target = "accountId")
    @Mapping(source = "journalAmount", target = "journalAmount")
    @Mapping(source = "journalId", target = "journalId")
    @Mapping(source = "journalType", target = "journalType")
    @Mapping(source = "lraId", target = "lraId")
    @Mapping(source = "lraState", target = "lraState")
    Journal dtoToJournal (JournalDto dto);

    List<JournalDto> toJournalDtos (List<Journal> journals);

    List<Journal> dtosToJournals (List<JournalDto> journalDtos);
}
