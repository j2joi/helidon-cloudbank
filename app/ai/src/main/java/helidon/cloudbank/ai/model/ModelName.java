// Copyright (c) 2024, Oracle and/or its affiliates.
// Licensed under the Universal Permissive License v 1.0 as shown at https://oss.oracle.com/licenses/upl/

package helidon.cloudbank.ai.model;


public record ModelName(String fullName)
    {
    public String provider()
        {
        return fullName.split("/")[0];
        }

    public String name()
        {
        return fullName.split("/")[1];
        }
    }
