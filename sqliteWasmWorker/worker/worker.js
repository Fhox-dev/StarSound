import sqlite3InitModule from '@sqlite.org/sqlite-wasm';

let sqlite3 = null;
let initializationError = null;
const databases = new Map();
const statements = new Map();
let nextDatabaseId = 0;
let nextStatementId = 0;

function sendError(id, error) {
    postMessage({ id, error: error instanceof Error ? error.message : String(error) });
}

function openRequest(id, data) {
    try {
        const databaseId = nextDatabaseId++;
        databases.set(databaseId, new sqlite3.oo1.OpfsDb(data.fileName));
        postMessage({ id, data: { databaseId } });
    } catch (error) {
        sendError(id, error);
    }
}

function prepareRequest(id, data) {
    try {
        const database = databases.get(data.databaseId);
        if (!database) throw new Error(`Unknown database: ${data.databaseId}`);

        const statementId = nextStatementId++;
        const statement = database.prepare(data.sql);
        statements.set(statementId, statement);
        const columnNames = [];
        for (let index = 0; index < statement.columnCount; index++) {
            columnNames.push(sqlite3.capi.sqlite3_column_name(statement, index));
        }
        postMessage({
            id,
            data: {
                statementId,
                parameterCount: sqlite3.capi.sqlite3_bind_parameter_count(statement),
                columnNames,
            },
        });
    } catch (error) {
        sendError(id, error);
    }
}

function stepRequest(id, data) {
    const statement = statements.get(data.statementId);
    if (!statement) {
        sendError(id, new Error(`Unknown statement: ${data.statementId}`));
        return;
    }

    try {
        statement.reset();
        statement.clearBindings();
        (data.bindings ?? []).forEach((value, index) => statement.bind(index + 1, value));

        const rows = [];
        const columnTypes = [];
        while (statement.step()) {
            if (columnTypes.length === 0) {
                for (let index = 0; index < statement.columnCount; index++) {
                    columnTypes.push(sqlite3.capi.sqlite3_column_type(statement, index));
                }
            }
            rows.push(statement.get([]));
        }
        postMessage({ id, data: { rows, columnTypes } });
    } catch (error) {
        sendError(id, error);
    }
}

function closeRequest(id, data) {
    try {
        if (data.statementId != null) {
            const statement = statements.get(data.statementId);
            if (!statement) throw new Error(`Unknown statement: ${data.statementId}`);
            statement.finalize();
            statements.delete(data.statementId);
        }
        if (data.databaseId != null) {
            const database = databases.get(data.databaseId);
            if (!database) throw new Error(`Unknown database: ${data.databaseId}`);
            database.close();
            databases.delete(data.databaseId);
        }
    } catch (error) {
        sendError(id, error);
    }
}

const commandHandlers = {
    open: openRequest,
    prepare: prepareRequest,
    step: stepRequest,
    close: closeRequest,
};

function handleMessage(event) {
    const request = event.data;
    if (!request || !request.data || typeof request.data.cmd !== 'string') {
        sendError(request?.id, new Error('Invalid SQLite worker request.'));
        return;
    }
    if (initializationError) {
        sendError(request.id, initializationError);
        return;
    }

    const handler = commandHandlers[request.data.cmd];
    if (!handler) {
        sendError(request.id, new Error(`Unknown SQLite worker command: ${request.data.cmd}`));
        return;
    }
    handler(request.id, request.data);
}

const queuedMessages = [];
onmessage = (event) => {
    if (sqlite3) handleMessage(event);
    else if (initializationError) sendError(event.data?.id, initializationError);
    else queuedMessages.push(event);
};

sqlite3InitModule()
    .then((module) => {
        sqlite3 = module;
        while (queuedMessages.length > 0) handleMessage(queuedMessages.shift());
    })
    .catch((error) => {
        initializationError = error;
        while (queuedMessages.length > 0) sendError(queuedMessages.shift().data?.id, error);
    });
