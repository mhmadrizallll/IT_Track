const oracledb = require("oracledb");
require("dotenv").config();

let pool;

async function connectDatabase() {
  try {
    pool = await oracledb.createPool({
      user: process.env.DB_USER,
      password: process.env.DB_PASSWORD,
      connectString: process.env.DB_CONNECT_STRING,

      poolMin: 1,
      poolMax: 5,
      poolIncrement: 1,
    });

    console.log("Oracle connection pool berhasil dibuat.");

    return pool;
  } catch (error) {
    console.error("Gagal membuat Oracle connection pool:");
    console.error(error.message);
    throw error;
  }
}

function getPool() {
  if (!pool) {
    throw new Error("Database pool belum diinisialisasi.");
  }

  return pool;
}

async function closeDatabase() {
  if (pool) {
    await pool.close(10);
    pool = null;
    console.log("Oracle connection pool ditutup.");
  }
}

module.exports = {
  connectDatabase,
  getPool,
  closeDatabase,
};
