*** Settings ***
Documentation     Run only against the empty local demonstration database.
Library           SeleniumLibrary    timeout=12s    run_on_failure=NONE
Suite Setup       Open Test Application
Suite Teardown    Close All Browsers
Test Setup        Go To Login
Test Teardown     Delete All Cookies

*** Variables ***
${ORIGIN}    http://127.0.0.1:3000

*** Test Cases ***
Invalid Login Can Be Retried
    Input Text    name:username    qa.root
    Input Password    name:password    invalid-lab-attempt
    Click Button    Entrar
    Wait Until Page Contains    Usuário ou senha inválidos.
    Wait Until Element Is Enabled    css:button.primary
    Sign In
    Wait Until Page Contains    Novo administrador

Create Edit And Deactivate Persist Across Reloads
    Sign In
    Click Button    css:button.primary
    Input Text    name:nome    Lia Sol
    Input Text    name:cargo    Analista
    Input Text    name:matricula    000742
    Checkbox Should Be Selected    name:ativo
    Click Button    Cadastrar funcionário
    Wait Until Page Contains    Dados salvos.
    Verify Persisted Employee    Ativo    Analista    ${True}
    Click Button    css:button[aria-label="Editar Lia Sol"]
    Input Text    name:cargo    Analista sênior
    Click Button    Salvar alterações
    Wait Until Page Contains    Dados salvos.
    Verify Persisted Employee    Ativo    Analista sênior    ${True}
    Click Button    css:button[aria-label="Inativar Lia Sol"]
    Handle Alert    action=ACCEPT
    Wait Until Page Contains    Funcionário inativado.
    Verify Persisted Employee    Inativo    Analista sênior    ${False}
    Element Should Be Disabled    css:button[aria-label="Inativar Lia Sol"]

Logout Clears Access
    Sign In
    Click Button    xpath://button[starts-with(.,'Sair')]
    Wait Until Page Contains Element    name:username
    Go To    ${ORIGIN}/gestao-funcionarios
    Wait Until Page Contains Element    name:username
    ${status}=    Execute Async Javascript    const done = arguments[0]; fetch('/api/funcionarios').then(r => done(r.status))
    Should Be Equal As Integers    ${status}    401

*** Keywords ***
Open Test Application
    ${options}=    Evaluate    selenium.webdriver.ChromeOptions()    modules=selenium.webdriver
    Call Method    ${options}    add_argument    --headless
    Call Method    ${options}    add_argument    --disable-dev-shm-usage
    ${binary}=    Set Variable    %{CHROME_BIN=}
    IF    $binary
        Evaluate    setattr($options, "binary_location", $binary)
    END
    Open Browser    ${ORIGIN}/register    chrome    options=${options}
    Set Window Size    1366    920
    Wait Until Page Contains Element    name:setup
    Input Text    name:username    qa.root
    Input Password    name:password    %{E2E_PASSWORD}
    Input Password    name:setup    %{BOOTSTRAP_KEY}
    Click Button    Cadastrar conta
    Wait Until Page Contains    Conta criada.

Go To Login
    Go To    ${ORIGIN}/login
    Wait Until Page Contains Element    name:username

Sign In
    Input Text    name:username    qa.root
    Input Password    name:password    %{E2E_PASSWORD}
    Click Button    Entrar
    Wait Until Page Contains    Atualizar lista

Verify Persisted Employee
    [Arguments]    ${status}    ${cargo}    ${active}
    Reload Page
    Wait Until Page Contains Element    css:tbody tr
    Table Cell Should Contain    css:table    2    2    ${cargo}
    Table Cell Should Contain    css:table    2    3    000742
    Table Cell Should Contain    css:table    2    4    ${status}
    ${records}=    Execute Async Javascript
    ...    const done = arguments[0]; fetch('/api/funcionarios').then(r => r.json()).then(rows => done(rows.filter(f => f.matricula === '000742')))
    Length Should Be    ${records}    1
    Should Be Equal    ${records}[0][nome]    Lia Sol
    Should Be Equal    ${records}[0][cargo]    ${cargo}
    Should Be Equal    ${records}[0][ativo]    ${active}
