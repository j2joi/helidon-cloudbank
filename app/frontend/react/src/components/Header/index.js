import React from "react";
import "./header.css";
import {useAuth} from "../Auth";
import {useNavigate} from "react-router-dom";

function Component() {

    let navigation = useNavigate();
    let auth = useAuth();
    let displayIfAuthenticated = auth.user !== null;

    const onSignOut = () => {
        auth.signOut(() => {
            navigation("/login")
        })
    }

    const username = auth.user;

    return (
        <header className="app-header">
            <div className={"container flex flex-row"}>
                <div className="title flex-grow-8 flex flex-col">
                    <div className={"flex flex-row"}>
                        <img></img>
                        <div className={"flex flex-col"}>
                            <h3 className="app-title">CloudBank built for Helidon</h3>
                            <div className={"app-description"}>An idiomatic Helidon Application for Microservices
                                
                            </div>
                        </div>

                    </div>
                </div>
                <div className={"actions flex flex-row"}>
                    { displayIfAuthenticated && <button onClick={ onSignOut } className={"app-button dark"}>Sign Out</button> }
                </div>
            </div>
        </header>
    )
}

export default Component;