package bitmanipulation

import chisel3._
import chisel3.util._

abstract class AbstractLeadingZerosCounter(bitWidth: Int) extends Module {
  val io = IO(new Bundle {
    val input = Input(UInt(bitWidth.W))
    val result = Output(UInt(log2Ceil(bitWidth + 1).W))
  })
}

// You may expect bitWidth to be a power of two.
class LeadingZerosCounter(bitWidth: Int)
    extends AbstractLeadingZerosCounter(bitWidth) {

  // check if bitWidth is a power of two and positive
  assert(bitWidth > 0 && (bitWidth % 2 == 0 || bitWidth == 1), "bitWidth is not a power of two")
  // if input = 1 return 0 if input = 0 return 1
  if(bitWidth == 1){
    io.result := !io.input
  }
  else {
    val wire = Wire(UInt(log2Ceil(bitWidth + 1).W))
    // if LeftCitc input is all zero then the number of leading 0 is bitwidth/2 + result of the right Circ
    // otherwise(if the input of leftCirc != 0) then # leading 0 is just the output of left Circ
    when(io.input(bitWidth-1, bitWidth / 2) === 0.U((bitWidth/2).W)){
      val RightCirc = Module(new LeadingZerosCounter(bitWidth / 2))
      RightCirc.io.input := io.input(bitWidth/2 - 1, 0)
      // we dont need to add bitWidth/2 and RightCirc.io.result since bitWidth/2 is a power of 2 
      // so it looks like 100...0
      wire := Mux(RightCirc.io.result(log2Ceil(bitWidth/2)) === 0.U, Cat(0.U(1.W), 1.U(1.W), RightCirc.io.result(log2Ceil(bitWidth/2)-1, 0)),
                  Cat(1.U(1.W), 0.U(1.W), RightCirc.io.result(log2Ceil(bitWidth/2) - 1, 0)))
    } .otherwise{  
      val LeftCirc = Module(new LeadingZerosCounter(bitWidth / 2))
      LeftCirc.io.input := io.input(bitWidth-1, bitWidth / 2)
      wire := LeftCirc.io.result
    }
    io.result := wire
  }
}
