'use client';
/*eslint-disable*/

import { nanoid } from 'nanoid';
import MessageBoxChat from '@/components/MessageBox';
import { CopyToClipboard } from "react-copy-to-clipboard";
import { ChatBody, OpenAIModel } from '@/types/types';
import {
  Box,
  Button,
  Flex,
  Icon,
  Img,
  Input,
  Select,
  Text,
  useToast,
  useColorModeValue,
} from '@chakra-ui/react';
import { useEffect, useState } from 'react';
import {
  MdAutoAwesome,
  MdContentCopy,
  MdPerson,
  MdRefresh
} from 'react-icons/md';
import Bg from '../public/img/chat/bg-image.png';

export default function Chat() {
  // chat ID
  const chatId = nanoid();
  // Input States
  const [inputOnSubmit, setInputOnSubmit] = useState<string>('');
  const [inputCode, setInputCode] = useState<string>('');
  const [context, setContext] = useState<string>('coherence');
  // Response message
  const [outputCode, setOutputCode] = useState<string>('');
  // ChatGPT model
  const [model, setModel] = useState<OpenAIModel>('gpt-3.5-turbo');
  // Loading state
  const [loading, setLoading] = useState<boolean>(false);

  // API Key
  // const [apiKey, setApiKey] = useState<string>(apiKeyApp);
  const borderColor = useColorModeValue('gray.200', 'whiteAlpha.200');
  const inputColor = useColorModeValue('navy.700', 'white');
  const iconColor = useColorModeValue('brand.500', 'white');
  const bgIcon = useColorModeValue(
    'linear-gradient(180deg, #FBFBFF 0%, #CACAFF 100%)',
    'whiteAlpha.200',
  );
  const brandColor = useColorModeValue('brand.500', 'white');
  const buttonBg = useColorModeValue('white', 'whiteAlpha.100');
  const gray = useColorModeValue('gray.500', 'white');
  const buttonShadow = useColorModeValue(
    '14px 27px 45px rgba(112, 144, 176, 0.2)',
    'none',
  );
  const textColor = useColorModeValue('navy.700', 'white');
  const placeholderColor = useColorModeValue(
    { color: 'gray.500' },
    { color: 'whiteAlpha.600' },
  );
  const toast = useToast();

  const callChatAPI = async (ctx = context, question = inputCode, chatModel = model) => {
    let apiKey = localStorage.getItem('apiKey');
    setInputOnSubmit(question);

    // Chat post conditions(maximum number of characters, valid message etc.)
    const maxCodeLength = model === 'gpt-3.5-turbo' ? 700 : 700;

    // if (!apiKey?.includes('sk-')) {
    //   alert('Please enter an API key.');
    //   return;
    // }

    if (!question) {
      alert('Please enter your message.');
      return;
    }

    if (question.length > maxCodeLength) {
      alert(
        `Please enter code less than ${maxCodeLength} characters. You are currently at ${inputCode.length} characters.`,
      );
      return;
    }
    setOutputCode(' ');
    setLoading(true);
    const controller = new AbortController();
    const body: ChatBody = {
      chatId,
      context: ctx,
      inputCode: question,
      model: chatModel,
      apiKey,
    };

    // -------------- Fetch --------------
    const response = await fetch('./api/chatAPI', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      signal: controller.signal,
      body: JSON.stringify(body),
    });

    if (!response.ok) {
      setLoading(false);
      if (response) {
        alert('Something went wrong went fetching from the API. Make sure to use a valid API key.');
      }
      return;
    }

    const data = response.body;

    if (!data) {
      setLoading(false);
      alert('Something went wrong');
      return;
    }

    const reader = data.getReader();
    const decoder = new TextDecoder();
    let done = false;

    while (!done) {
      setLoading(true);
      const { value, done: doneReading } = await reader.read();
      done = doneReading;
      const chunkValue = decoder.decode(value);
      setOutputCode((prevCode) => prevCode + chunkValue);
    }

    setLoading(false);
  };

  const handleChange = (Event: any) => {
    setInputCode(Event.target.value);
  };

  const handleKeyPress = async (Event: any) => {
    if (Event.key === 'Enter') {
      await callChatAPI();
    }
  };

  const handleQuestionSelection = async (Event: any) => {
    if (Event.target.value) {
      await callChatAPI(context, Event.target.value);
    }
  };

  const handleSubmit = async () => {
    await callChatAPI();
  };

  const onModelChange = async (model: OpenAIModel) => {
    setModel(model);
    await callChatAPI(context, inputOnSubmit, model);
  };

  return (
    <Flex
      w="100%"
      pt={{ base: '70px', md: '0px' }}
      direction="column"
      position="relative"
    >
      <Img
        src={Bg.src}
        position={'absolute'}
        w="350px"
        left="50%"
        top="50%"
        transform={'translate(-50%, -50%)'}
      />
      <Flex
        direction="column"
        mx="auto"
        w={{ base: '100%', md: '100%', xl: '100%' }}
        minH={{ base: '75vh', '2xl': '95vh' }}
        maxW="1000px"
      >
        {/* Model Change */}
        <Flex direction={'column'} w="100%" mb={outputCode ? '20px' : 'auto'}>
          <Flex
            mx="auto"
            zIndex="2"
            w="max-content"
            mb="20px"
            borderRadius="60px"
          >
            <Flex
              cursor={'pointer'}
              transition="0.3s"
              justify={'center'}
              align="center"
              bg={model === 'gpt-3.5-turbo' ? buttonBg : 'transparent'}
              w="200px"
              h="70px"
              boxShadow={model === 'gpt-3.5-turbo' ? buttonShadow : 'none'}
              borderRadius="14px"
              color={textColor}
              fontSize="18px"
              fontWeight={'700'}
              onClick={() => onModelChange('gpt-3.5-turbo')}
            >
              <Flex
                borderRadius="full"
                justify="center"
                align="center"
                bg={bgIcon}
                me="10px"
                h="39px"
                w="39px"
              >
                <Icon
                  as={MdAutoAwesome}
                  width="20px"
                  height="20px"
                  color={iconColor}
                />
              </Flex>
              GPT-3.5
            </Flex>
            <Flex
              cursor={'pointer'}
              transition="0.3s"
              justify={'center'}
              align="center"
              bg={model === 'gpt-4o' ? buttonBg : 'transparent'}
              w="200px"
              h="70px"
              boxShadow={model === 'gpt-4o' ? buttonShadow : 'none'}
              borderRadius="14px"
              color={textColor}
              fontSize="18px"
              fontWeight={'700'}
              onClick={() => onModelChange('gpt-4o')}
            >
              <Flex
                borderRadius="full"
                justify="center"
                align="center"
                bg={bgIcon}
                me="10px"
                h="39px"
                w="39px"
              >
                <Icon
                  as={MdAutoAwesome}
                  width="20px"
                  height="20px"
                  color={iconColor}
                />
              </Flex>
              GPT-4
            </Flex>
            <Flex
              cursor={'pointer'}
              transition="0.3s"
              justify={'center'}
              align="center"
              bg={model === 'coherence-ai' ? buttonBg : 'transparent'}
              w="200px"
              h="70px"
              boxShadow={model === 'coherence-ai' ? buttonShadow : 'none'}
              borderRadius="14px"
              color={textColor}
              fontSize="18px"
              fontWeight={'700'}
              onClick={() => onModelChange('coherence-ai')}
            >
              <Flex
                borderRadius="full"
                justify="center"
                align="center"
                bg={bgIcon}
                me="10px"
                h="39px"
                w="39px"
              >
                <Icon
                  as={MdAutoAwesome}
                  width="20px"
                  height="20px"
                  color={iconColor}
                />
              </Flex>
              Coherence AI
            </Flex>
          </Flex>

        </Flex>
        {/* Main Box */}
        <Flex
          direction="column"
          w="100%"
          mx="auto"
          display={outputCode ? 'flex' : 'none'}
          mb={'auto'}
        >
          <Flex w="100%" align={'center'} mb="10px">
            <Flex
              borderRadius="full"
              justify="center"
              align="center"
              bg={'transparent'}
              border="1px solid"
              borderColor={borderColor}
              me="20px"
              h="40px"
              minH="40px"
              minW="40px"
            >
              <Icon
                as={MdPerson}
                width="20px"
                height="20px"
                color={brandColor}
              />
            </Flex>
            <Flex
              p="20px"
              border="1px solid"
              borderColor={borderColor}
              borderRadius="14px"
              w="100%"
              zIndex={'2'}
            >
              <Text
                color={textColor}
                py="10px"
                fontWeight="600"
                fontSize={{ base: 'sm', md: 'md' }}
                //lineHeight={{ base: '24px', md: '26px' }}
              >
                {inputOnSubmit}
              </Text>
              <Button
                  bg="transparent"
                  ms="auto"
                  px="22px"
                  py="22px"
                  width="20px"
                  height="20px"
                  onClick={e => callChatAPI(context, inputOnSubmit, model)}
              >
                  <Icon
                    cursor="pointer"
                    as={MdRefresh}
                    width="20px"
                    height="20px"
                    color={gray}
                  />
              </Button>
              <Button
                  bg="transparent"
                  ms="0px"
                  px="22px"
                  py="22px"
                  width="20px"
                  height="20px"
              >
                <CopyToClipboard text={inputOnSubmit}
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
          </Flex>
          <Flex w="100%">
            <Flex
              borderRadius="full"
              justify="center"
              align="center"
              bg={'linear-gradient(15.46deg, #4A25E1 26.3%, #7B5AFF 86.4%)'}
              me="20px"
              h="40px"
              minH="40px"
              minW="40px"
            >
              <Icon
                as={MdAutoAwesome}
                width="20px"
                height="20px"
                color="white"
              />
            </Flex>
            <MessageBoxChat output={outputCode} />
          </Flex>
        </Flex>
        {/* Chat Input */}
        <Flex
          ms={{ base: '0px', xl: '60px' }}
          mt="20px"
          justifySelf={'flex-end'}
        >
            <Select
                minH="54px"
                h="100%"
                w="100%"
                p="15px 20px"
                fontSize="sm"
                fontWeight="500"
                placeholder="Select one of the predefined questions:"
                variant={"flushed"}
                onChange={handleQuestionSelection}>
              <option></option>
              <option>What are some of the major new features in Coherence 14.1.1.2206</option>
              <option>What are some of the major new features in WebLogic 14.1.1.0?</option>
              <option>What are some of the major new features in Oracle DB 23ai?</option>
              <option>What do I need to do to create Oracle DB 23ai table that will store text and vector embeddings?</option>
              <option>How would I create HNSW index on Oracle DB 23ai table and perform vector similarity search that would return 3 most similar text chunks?</option>
              <option>What are Portable Types in Coherence?</option>
              <option>How would I implement a Coherence @PortableType?</option>
              <option>Give me a code example for @PortableType Person with name, age and address properties.</option>
              <option>How can I start Coherence cluster member using Bootstrap API?</option>
              <option>How can I enable CDI integration in Coherence?</option>
              <option>How can I inject Coherence NamedMap instance into CDI managed beans?</option>
              <option>How would I inject CDI managed bean into Coherence cache config?</option>
            </Select>
        </Flex>
        <Flex
          ms={{ base: '0px', xl: '60px' }}
          mt="20px"
          mb="25px"
          justifySelf={'flex-end'}
        >
          <Input
            minH="54px"
            h="100%"
            border="1px solid"
            borderColor={borderColor}
            borderRadius="45px"
            p="15px 20px"
            me="10px"
            fontSize="sm"
            fontWeight="500"
            _focus={{ borderColor: 'none' }}
            color={inputColor}
            _placeholder={placeholderColor}
            placeholder="Type your message here..."
            onChange={handleChange}
            onKeyDown={handleKeyPress}
          />
          <Button
            variant="primary"
            py="20px"
            px="16px"
            fontSize="sm"
            borderRadius="45px"
            ms="auto"
            w={{ base: '160px', md: '210px' }}
            h="54px"
            _hover={{
              boxShadow:
                '0px 21px 27px -10px rgba(96, 60, 255, 0.48) !important',
              bg: 'linear-gradient(15.46deg, #4A25E1 26.3%, #7B5AFF 86.4%) !important',
              _disabled: {
                bg: 'linear-gradient(15.46deg, #4A25E1 26.3%, #7B5AFF 86.4%)',
              },
            }}
            onClick={handleSubmit}
            isLoading={loading ? true : false}
          >
            Submit
          </Button>
        </Flex>

      </Flex>
    </Flex>
  );
}
