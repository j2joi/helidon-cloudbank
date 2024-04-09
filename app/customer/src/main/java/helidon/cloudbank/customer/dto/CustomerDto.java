// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/
package helidon.cloudbank.customer.dto;

public record CustomerDto(long id, String customerName, String email) {
    // public CustomerDto(String username) {
    //     this(-1,username, "Unknown");
    // }
}