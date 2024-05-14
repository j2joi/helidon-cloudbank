import React, {useEffect, useState} from 'react';

function Transfer() {

    const [sources, setSources] = useState([]);
    const [destinations, setDestinations] = useState([]);
    const [transferDate, setTransferDate] = useState("");
    const [recipient, setRecipient] = useState("");
    const [sender, setSender] = useState("");
    const [amount, setAmount] = useState(0);
    const [memo, setMemo] = useState("");
    const [hasError, setError] = useState(false);
    // const [error, setError] = useState(null);
    const [responseData, setResponseData] = useState("");

    // Load source and destination accounts
    // useEffect( async () => {

    //     const getAvailableAccounts = async () => {
    //         let options = {};
    //         await fetch(`${process.env.REACT_APP_API_EP}/myaccounts/1`, options)
    //             .then( res => res.json() )
    //             .then( data => {
    //                 setSources(data.sources);
    //                 // setDestinations(data.destinations);
    //                 setDestinations(data.sources);
    //             })
    //             .catch( err => {
    //                 setError(err);
    //             })
    //     }

    //     await getAvailableAccounts();
    // }, []);

    useEffect( () => {
        async function getAvailableAccounts(){
            // let options = {mode: "no-cors",};
            // let options = {method: 'GET',
            // headers: {
            //   Accept: 'application/json',
            // },};
            let options = {};
            await fetch(`${process.env.REACT_APP_API_EP}/myaccounts/1`, options)
                .then( res => res.json() )
                .then( data => {
                    console.log(data)
                    // setSources(data.sources);
                    setSources(data);
                    // setDestinations(data.destinations);
                    // setDestinations(data.sources);
                })
                .catch( err => {
                    // ErrorService.log(err)    
                    console.log(err)
                    setError(true);
                })
            // console.log(`${process.env.REACT_APP_API_EP}/myaccounts/1`);
            // console.log("url above");
            // const ep_url=new Request(`${process.env.REACT_APP_API_EP}/myaccounts/1`);
            // try{
            //     const res = await fetch(ep_url,options);
            //     console.log(res);
            //     if (!res.ok) {
            //         console.err(`Error! status: ${res.status}`)
            //         throw new Error(`Error! status: ${res.status}`);
            //     }
            //     const data = await res.json();
            //     console.log(data);
            //     setSources(data.sources);
            //     setDestinations(data.sources);
            //     return;
            // }catch(error){
            //     console.log(error);
            //     setError(true);
            // }        
        }
        getAvailableAccounts();
    }, []);

    let handleSubmit = async () => {
        let data = JSON.stringify({
            transferDate: new Date(transferDate),
            // recipient: recipient,
            // sender: sender,
            // amount: amount,
            // memo: memo
            toAccountId: recipient,
            fromAccountId: sender,
            amount: amount,
            memo: memo,
            customerId: 1         
        })

        let options = {
            method: "POST",
            headers: {
                'Content-Type': 'application/json'
            },
            body: data
        }

        await fetch(`${process.env.REACT_APP_API_EP}/transfer`, options)
            .then( res => {
                return res.json();
            })
            .then( data => {
                console.log(data)
                let resp=JSON.stringify(data)
                setResponseData(resp);
            })
            .catch( err => {
                setError(err);
                setResponseData(err);
            })
    }

    let handleTransferDateChange = e => { setTransferDate(e.target.value )}
    let handleRecipientChange = e => { setRecipient(e.target.value )}
    let handleSenderChange = e => { setSender(e.target.value )}
    let handleAmountChange = e => { setAmount(e.target.value )}
    let handleMemoChange = e => { setMemo(e.target.value )}

    let source_options = () => {
        console.log("set options based on fromAccount");
        console.log(sources);
        if (sources && sources.length) {
            console.log('building list of fromAccount')
            let options = [<option className={"option"} value={null} key={-1}>Select a bank account as a source</option>];
            let items = sources.map( (source, index) => <option className={"option"} value={source.accountId} key={index}>{source.accountName}</option>)
            return [...options, ...items];
        }
        if (hasError) {
            console.log('An error was thrown fetching fromAccount')
            return <option className={"option"} value={null} disabled={true}>Sorry, Unable to retrieve accounts!</option>;
        } 
        console.log('No fromAccount where fetched for this user')
        return <option className={"option"} value={null} disabled={true}>No bank accounts are available as a source</option>;

    }

    let destination_options = () => {

        if (destinations && destinations.length) {
            let options = [<option className={"option"} value={null} key={-1}>Select a bank account as a destination</option>];
            let items = destinations.map( (destinations, index) => <option className={"option"} value={destinations.recordId} key={index}>{destinations.accountName}</option>)
            return [...options, ...items];
        }
        return <option className={"option"} value={null} disabled={true}>No bank accounts are available as a destination</option>;
    }

    return (
        <div className={"container flex flex-row transfer-block"}>
            <div className={"flex flex-row rows"}>


                <div className={"fields form flex-grow-3"}>
                    <div id={"transfer"} className={"flex flex-col"}>

                        <h4 className={"title"}>Transfer Money</h4>

                        <div className={"transfer sender field flex flex-col"}>
                            <label htmlFor={"app-transfer-source"}>Transfer from</label>
                            <select id={"app-transfer-source"} className={"app-field"} required={true} onChange={ handleSenderChange } value={sender}>
                                {source_options()}
                            </select>
                        </div>

                        <div className={"transfer recipient field flex flex-col"}>
                            <label htmlFor={"app-transfer-source"}>Transfer to</label>
                            {/* <select id={"app-transfer-source"} className={"app-field"} required={true} onChange={ handleRecipientChange } value={recipient}>
                                {destination_options()}
                            </select> */}
                            <input type={"number"} id={"app-transfer-source"} className={"app-field"} required={true} onChange={ handleRecipientChange } value={recipient}/>
                        </div>

                        <div className={"transfer date field flex flex-col"}>
                            <label htmlFor={"app-transfer-date"}>Scheduled Date of Transfer</label>
                            <input type={"date"} id={"app-transfer-date"} className={"app-field"} required={true} onChange={ handleTransferDateChange } value={transferDate}/>
                        </div>

                        <div className={"amount amount field flex flex-col"}>
                            <label htmlFor={"app-transfer-amount"}><strong>Amount</strong></label>
                            <div className={"flex flex-row amount-with-currency"}>
                                <span className={"currency"}>$</span>
                                <input type={"number"} id={"app-transfer-amount"} className={"app-field flex-grow-9"} required={true} onChange={ handleAmountChange } value={amount}/>
                            </div>
                        </div>

                        <div className={"memo memo field flex flex-col"}>
                            <label htmlFor={"app-transfer-memo"}>Memo <em>(Optional)</em></label>
                            <input type={"text"} placeholder={"car, bills, loan, etc."} id={"app-transfer-memo"} className={"app-field"} onChange={ handleMemoChange } value={memo}/>
                        </div>
                        <div className={"actions flex flex-col"}>
                            <input type={"submit"} className={"submit app-button"} value={"Submit Transfer"} onClick={ handleSubmit }/>
                        </div>
                    </div>
                </div>
                <div className={"guide flex-grow-6"}>
                    <h4 className={"title"}>Guide</h4>
                    <div className={"response flex flex-col"}>
                        <h5 className={"response-title"}>Response</h5>
                        <textarea placeholder={""} readOnly={true} value={responseData} className={"output"}/>
                    </div>
                </div>

            </div>
        </div>
    )
}

export default Transfer;