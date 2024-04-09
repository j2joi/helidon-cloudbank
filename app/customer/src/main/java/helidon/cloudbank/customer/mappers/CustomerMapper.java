// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
package helidon.cloudbank.customer.mappers;

import helidon.cloudbank.customer.model.Customer;

import org.mapstruct.InheritInverseConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Mappings;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;
import java.util.List;

import helidon.cloudbank.customer.dto.CustomerDto;
import helidon.cloudbank.customer.dto.CustomerSecureDto;


@Mapper(
    componentModel = MappingConstants.ComponentModel.CDI,
    unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface CustomerMapper {

    CustomerMapper INSTANCE = Mappers.getMapper( CustomerMapper.class );
    
    @Mappings({
        @Mapping(target = "id", source = "id"),
        @Mapping(target = "customerName", source = "name"),
        @Mapping(target = "email", source = "email"),
    })
    CustomerDto customerToCustomerDto(Customer customer);

    @InheritInverseConfiguration
    Customer fromCustomerDto(CustomerDto customerDto);
    // Future use
    // @Mapping(target = "password", source = "password")
    // CustomerSecureDto customerToCustomerSecureDto(Customer customer);

    List<CustomerDto> customersToCustomerDtos(List<Customer> customers);    

}
