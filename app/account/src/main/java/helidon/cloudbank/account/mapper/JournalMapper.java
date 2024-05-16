// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

package helidon.cloudbank.account.mapper;

import helidon.cloudbank.dto.JournalDto;
import helidon.cloudbank.account.model.Journal;
import org.mapstruct.*;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper(
        componentModel = MappingConstants.ComponentModel.CDI,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)

public interface JournalMapper {

    JournalMapper INSTANCE = Mappers.getMapper(JournalMapper.class);

    @Mappings({
            @Mapping(source = "accountId", target = "accountId"),
            @Mapping(source = "journalAmount", target = "journalAmount"),
            @Mapping(source = "journalId", target = "journalId"),
            @Mapping(source = "journalType", target = "journalType"),
            @Mapping(source = "lraId", target = "lraId"),
            @Mapping(source = "lraState", target = "lraState"),
            @Mapping(target = "withLraState",ignore=true)
        }
    )
    JournalDto journalToJournalDto (Journal journal);

    @InheritInverseConfiguration
    Journal dtoToJournal (JournalDto dto);

    List<JournalDto> toJournalDtos (List<Journal> journals);

    List<Journal> dtosToJournals (List<JournalDto> journalDtos);
}
