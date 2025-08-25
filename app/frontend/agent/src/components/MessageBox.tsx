import Markdown from 'react-markdown'
import {Prism as SyntaxHighlighter} from 'react-syntax-highlighter'
import {tomorrow} from 'react-syntax-highlighter/dist/esm/styles/prism'
import { CopyToClipboard } from 'react-copy-to-clipboard'
import {
    Box,
    Button,
    Flex,
    Icon,
    useToast,
    useColorModeValue,
} from '@chakra-ui/react';
import Card from '@/components/card/Card'
import {MdContentCopy} from "react-icons/md";

export default function MessageBox(props: { output: string }) {
  const { output } = props
  const textColor = useColorModeValue('navy.700', 'white')
  const gray = useColorModeValue('gray.500', 'white');
  const toast = useToast();

  return (
    <Card
      display={output ? 'flex' : 'none'}
      px="22px !important"
      pl="22px !important"
      color={textColor}
      minH="450px"
      fontSize={{ base: 'sm', md: 'md' }}
      lineHeight={{ base: '24px', md: '26px' }}
      fontWeight="500"
    >
      <Markdown
          className="font-medium"
          children={output ? output : ''}
          components={{
            code(props)
              {
              const {children, className, node, ...rest} = props
              const match = /language-(\w+)/.exec(className || '')
              const source = String(children).replace(/\n$/, '')
              return match ? (
                  <Flex position={"relative"}>
                      <SyntaxHighlighter
                          {...rest}
                          children={source}
                          language={match[1]}
                          style={tomorrow}
                          customStyle={{width: "100%"}}
                      />
                      <Button
                          bg="transparent"
                          pos="absolute"
                          top="12px"
                          right="3px"
                          py="20px"
                          px="20px"
                          width="20px"
                          height="20px"
                      >
                        <CopyToClipboard text={source}
                                         onCopy={(text, result) => {
                                            if (result) {
                                              toast({
                                                title: 'Copied!',
                                                position: 'top',
                                                status: 'success',
                                                isClosable: false,
                                                duration: 1000,
                                              });
                                         }}}>
                            <Icon
                              cursor="pointer"
                              as={MdContentCopy}
                              width="20px"
                              height="20px"
                              color={gray}
                            />
                        </CopyToClipboard>
                      </Button>
                  </Flex>
              ) : (
                         <code {...rest} className={className}>
                           {children}
                         </code>
                     )
              }
          }}
      />

    </Card>
  )
}
