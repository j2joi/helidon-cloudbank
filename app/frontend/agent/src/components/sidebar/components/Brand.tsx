'use client';
// Chakra imports
import {Flex, Text, useColorModeValue} from '@chakra-ui/react';

import { HSeparator } from '@/components/separator/Separator';

export function SidebarBrand() {
  //   Chakra color mode
  let logoColor = useColorModeValue('navy.700', 'white');

  return (
    <Flex flexDirection="column">
        <Flex>
            <Text
              color={"black"}
              fontWeight="700"
              fontSize="2em"
            >
              CloudBank-SidebarBrad-Brand.tsx
            </Text>
        </Flex>
        <Flex>
            <Text
              px="7px"
              color={"black"}
              fontWeight="300"
              fontSize="2em"
            >
              ,Alfred
            </Text>
        </Flex>
      <HSeparator mb="20px" w="284px" />
    </Flex>
  );
}

export default SidebarBrand;
