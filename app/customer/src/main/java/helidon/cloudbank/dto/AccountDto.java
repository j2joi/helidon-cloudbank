package helidon.cloudbank.dto;

import java.util.Date;

public record AccountDto(long id, String name, String type, long customer, long balance, Date openedDate) {}
