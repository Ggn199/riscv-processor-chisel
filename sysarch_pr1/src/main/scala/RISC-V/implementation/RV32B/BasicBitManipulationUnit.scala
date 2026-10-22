package RISCV.implementation.RV32B

import chisel3._
import chisel3.util._

import RISCV.interfaces.generic.AbstractExecutionUnit
import RISCV.model._
import bitmanipulation.AbstractLeadingZerosCounter
import chisel3.util.experimental.decode.decoder

class BasicBitManipulationUnit(
    genLeadingZerosCounter: () => AbstractLeadingZerosCounter
) extends AbstractExecutionUnit(InstructionSets.BasicBit) {
  io.misa := "b01__0000__0_00000_00000_00000_00000_00010".U

  val leadingZerosCounter = Module(genLeadingZerosCounter())
  // DONTCARE is undefined which not something that I really want
  // so I dont really trust it, what if it starts overwriting my data?
  // so i assign them to be safe, but not sure about all the assignments tho especially io_trap
  io.stall := STALL_REASON.NO_STALL
  // io_data <> DontCare
  io_data.data_be := 0.U
  io_data.data_wdata := 0.U
  io_data.data_addr := 0.U
  io_data.data_req := false.B
  io_data.data_we := false.B

  io_reg.reg_write_en := false.B          
  io_reg.reg_write_data := 0.U            
  io_reg.reg_rd  := io.instr(11, 7)
  io_reg.reg_rs1 := io.instr(19, 15)
  // clz, ctz, cpop have opcode 0010011 and need only one reg
  // min, max, minu, maxu have opcode 0110011 and need 2 regs
  io_reg.reg_rs2 := Mux(io.instr(5) === 1.U, io.instr(24, 20), 0.U)
  // io_pc <> DontCare
  
  // io_reset <> DontCare
  // io_trap <> DontCare
  // copied from RV32I file
  io_trap.trap_valid := false.B
  io_trap.trap_reason := TRAP_REASON.NONE


  leadingZerosCounter.io.input := 0.U
  switch(instr_type){
    is(RISCV_TYPE.clz){
      io_reg.reg_write_en := true.B
      leadingZerosCounter.io.input := io_reg.reg_read_data1
      io_reg.reg_write_data := leadingZerosCounter.io.result
    }
    is(RISCV_TYPE.ctz){
      io_reg.reg_write_en := true.B
      leadingZerosCounter.io.input := Reverse(io_reg.reg_read_data1)
      io_reg.reg_write_data := leadingZerosCounter.io.result
    }
    is(RISCV_TYPE.cpop){
      io_reg.reg_write_en := true.B
      io_reg.reg_write_data := PopCount(io_reg.reg_read_data1) 
    }
    is(RISCV_TYPE.min){
      io_reg.reg_write_en := true.B
      io_reg.reg_write_data := Mux(io_reg.reg_read_data1.asSInt < io_reg.reg_read_data2.asSInt,
                                   io_reg.reg_read_data1, io_reg.reg_read_data2)
    }
    is(RISCV_TYPE.max){
      io_reg.reg_write_en := true.B
      io_reg.reg_write_data := Mux(io_reg.reg_read_data1.asSInt > io_reg.reg_read_data2.asSInt,
                                   io_reg.reg_read_data1, io_reg.reg_read_data2)
    }
    is(RISCV_TYPE.minu){
      io_reg.reg_write_en := true.B
      io_reg.reg_write_data := Mux(io_reg.reg_read_data1.asUInt < io_reg.reg_read_data2.asUInt,
                                   io_reg.reg_read_data1, io_reg.reg_read_data2)
    }
    is(RISCV_TYPE.maxu){
      io_reg.reg_write_en := true.B
      io_reg.reg_write_data := Mux(io_reg.reg_read_data1.asUInt > io_reg.reg_read_data2.asUInt,
                                   io_reg.reg_read_data1, io_reg.reg_read_data2)
    }
  }
  io_pc.pc_we := true.B
  io_pc.pc_wdata := io_pc.pc + 4.U
}
