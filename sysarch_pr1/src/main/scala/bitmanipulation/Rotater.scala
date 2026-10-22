package bitmanipulation

import chisel3._
import chisel3.util._

abstract class AbstractFixedRotater(bitWidth: Int) extends Module {
  val io = IO(new Bundle {
    val input = Input(UInt(bitWidth.W))
    val result = Output(UInt(bitWidth.W))
  })
}

class FixedRotater(bitWidth: Int, shamt: Int)
  extends AbstractFixedRotater(bitWidth) {
  assert(shamt >= 0)
  val wire = Wire(Vec(bitWidth, Bool()))
  for (i <- 0 until bitWidth) {
    wire((i + bitWidth - (shamt % bitWidth)) % bitWidth) := io.input(i)
  }
  io.result := wire.asUInt

}

abstract class AbstractSequentialRotater(bitWidth: Int) extends Module {
  val io = IO(new Bundle {
    val input = Input(UInt(bitWidth.W))
    val shamt = Input(UInt(log2Ceil(bitWidth).W))
    val start = Input(Bool())
    val done = Output(Bool())
    val result = Output(UInt(bitWidth.W))
  })
}

class SequentialRotater(bitWidth: Int, generator: () => AbstractFixedRotater)
    extends AbstractSequentialRotater(bitWidth) {

    val Rotater = Module(generator())
    Rotater.io <> DontCare
    // to be done
    val reg = Reg(UInt(bitWidth.W))
    reg := io.input
    val shamtReg = Reg(UInt(bitWidth.W))
    shamtReg := io.shamt
    when(io.start === true.B) {
      when(io.shamt === 0.U){
        io.done := true.B
        io.result := io.input
      }otherwise {
        shamtReg := io.shamt - 1.U
        Rotater.io.input := io.input
        reg := Rotater.io.result
        io.done := false.B
        io.result := reg
      }
    }.elsewhen(shamtReg > 0.U) {
      Rotater.io.input := reg
      reg := Rotater.io.result
      shamtReg := shamtReg - 1.U
      io.done := false.B
      io.result := reg
    }.otherwise {
      io.done := true.B
      io.result := reg
    }
}
